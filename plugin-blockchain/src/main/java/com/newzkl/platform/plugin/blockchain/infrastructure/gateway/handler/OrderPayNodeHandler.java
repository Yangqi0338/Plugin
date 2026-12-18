package com.newzkl.platform.plugin.blockchain.infrastructure.gateway.handler;

import cn.hutool.core.collection.CollUtil;
import cn.hutool.core.util.StrUtil;
import cn.hutool.json.JSONObject;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.newzkl.platform.base.biz.account.application.service.UserQueryService;
import com.newzkl.platform.base.biz.account.model.vo.MemberVO;
import com.newzkl.platform.base.biz.goods.application.goods.service.goods.GoodsQueryService;
import com.newzkl.platform.base.biz.goods.application.goods.service.spu.SpuCategoryService;
import com.newzkl.platform.base.biz.goods.model.biz.vo.CategoryLayerVO;
import com.newzkl.platform.base.biz.goods.model.goods.vo.spu.SpuVO;
import com.newzkl.platform.base.biz.order.application.service.QueryService;
import com.newzkl.platform.base.biz.order.model.req.query.OrderQuery;
import com.newzkl.platform.base.biz.order.model.vo.OrderRes;
import com.newzkl.platform.base.biz.order.model.vo.OrderVO;
import com.newzkl.platform.base.biz.order.model.vo.SkuOrderVO;
import com.newzkl.platform.base.common.core.model.enums.CommonEnum;
import com.newzkl.platform.base.common.core.model.money.Money;
import com.newzkl.platform.base.common.ddd.model.enums.blockchain.BlockchainEnum.BizType;
import com.newzkl.platform.base.common.ddd.model.enums.finance.PurseEnum;
import com.newzkl.platform.base.common.ddd.model.enums.order.OrderEnum;
import com.newzkl.platform.plugin.blockchain.model.dto.BlockEvidenceDTO;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * 订单支付成功上链节点
 *
 * @author noah
 */
@Slf4j
@Component
public class OrderPayNodeHandler extends AbstractEvidenceNodeHandler {
    /**
     * 支付成功后仍有效的订单状态 (画像统计口径, 待发货/待收货/已收货/已完成)
     */
    private static final List<OrderEnum.State> PAID_STATES = List.of(
            OrderEnum.State.WAIT_DELIVER, OrderEnum.State.WAIT_RECEIVE,
            OrderEnum.State.DOWN_RECEIVE, OrderEnum.State.SUCCESS);
    /**
     * 画像回查分页大小
     */
    private static final int PORTRAIT_PAGE_SIZE = 200;
    /**
     * 画像回查分页上限 (防御性封顶, 超出按已取数据计算)
     */
    private static final int PORTRAIT_MAX_PAGE = 20;
    /**
     * 常购类目回查商品数上限 (按下单量取前几个 SPU 翻译类目)
     */
    private static final int FAVORITE_SPU_LIMIT = 8;
    /**
     * 订单查询服务
     */
    private final QueryService orderQueryService;
    /**
     * 会员查询服务 (消费画像会员昵称/头像/性别)
     */
    private final UserQueryService userQueryService;
    /**
     * 类目查询服务 (常购类目一级类目名翻译)
     */
    private final SpuCategoryService spuCategoryService;
    /**
     * 商品查询服务 (常购类目 SPU 类目回查)
     */
    private final GoodsQueryService goodsQueryService;

    public OrderPayNodeHandler(QueryService orderQueryService, UserQueryService userQueryService,
                               SpuCategoryService spuCategoryService, GoodsQueryService goodsQueryService) {
        super(BizType.ORDER_PAY, "orderId");
        this.orderQueryService = orderQueryService;
        this.userQueryService = userQueryService;
        this.spuCategoryService = spuCategoryService;
        this.goodsQueryService = goodsQueryService;
    }

    @Override
    protected List<BlockEvidenceDTO> assemble(String bizNo, JSONObject payload) {
        OrderQuery query = new OrderQuery();
        query.setOrderIdList(List.of(Long.parseLong(bizNo)));
        Page<OrderRes> page = orderQueryService.orderAggVOList(query);
        OrderRes order = page == null || CollUtil.isEmpty(page.getRecords()) ? null : page.getRecords().get(0);
        if (order == null) {
            log.warn("业务单据查询为空, 不产生存证记录, event : {}, orderId : {}", bizType().getEvent(),bizNo);
            return List.of();
        }
        String summary = StrUtil.format("交易单 {} 支付成功，支付金额 {} 元", order.getOrderNo(), order.getAmount().getPayAmount());
        String subject = buildSubject(order);
        // 业务发生时间: 负载 occurredAt 优先, 缺失回查单据支付时间
        LocalDateTime bizTime = payload.getLocalDateTime("occurredAt", null) != null
                ? payload.getLocalDateTime("occurredAt", null) : order.getPayTime();
        List<BlockEvidenceDTO> records = new ArrayList<>();
        for (PurseEnum.User role : bizType().getChainRoles()) {
            Long accountId = accountIdOf(order, role);
            if (accountId == null) {
                log.info("角色归属缺失, 跳过该角色存证, event : {}, role : {}, orderId : {}", bizType().getEvent(),role, bizNo);
                continue;
            }
            BlockEvidenceDTO record = newRecord(role, accountId, summary);
            record.setBizGroupNo(order.getOrderNo());
            // 门店维度进存证, 上链成功事件透传 BI 做门店级统计
            record.setStoreId(order.getStoreId());
            record.setSubject(subject);
            record.setBizTime(bizTime);
            records.add(record);
        }
        return records;
    }

    /**
     * 构建展示主体快照 (订单结构化字段, 组装时点定格, 供前端自解析)
     *
     * <p>订单数据集行与消费数据集行共用本快照: 顶层为订单要素, portrait 子对象为消费画像
     * (组装时点现算, 画像口径见 fillPortrait); 画像计算失败只缺画像键, 不影响订单存证</p>
     *
     * @param order 交易单
     * @return 快照 JSON: orderNo/payAmount/orderTime/goodsCount/spuNames/portrait; 订单号缺失返回 null
     */
    private String buildSubject(OrderRes order) {
        if (StrUtil.isBlank(order.getOrderNo())) {
            return null;
        }
        JSONObject subject = new JSONObject();
        subject.set("orderNo", order.getOrderNo());
        if (order.getAmount() != null && order.getAmount().getPayAmount() != null) {
            subject.set("payAmount", order.getAmount().getPayAmount().toString());
        }
        if (order.getOrderTime() != null) {
            subject.set("orderTime", order.getOrderTime().toString());
        }
        Integer goodsCount = goodsCount(order);
        if (goodsCount != null) {
            subject.set("goodsCount", goodsCount);
        }
        List<String> spuNames = spuNames(order);
        if (!spuNames.isEmpty()) {
            subject.set("spuNames", spuNames);
        }
        fillPortrait(subject, order);
        return subject.toString();
    }

    /**
     * 订单商品数合计 (SKU 行购买数量求和, 无 SKU 行返回 null)
     *
     * @param order 交易单
     * @return 商品数量, 无法计算返回 null
     */
    private Integer goodsCount(OrderRes order) {
        if (CollUtil.isEmpty(order.getSkuOrderList())) {
            return null;
        }
        int count = 0;
        boolean hit = false;
        for (SkuOrderVO sku : order.getSkuOrderList()) {
            if (sku != null && sku.getCount() != null) {
                count += sku.getCount();
                hit = true;
            }
        }
        return hit ? count : null;
    }

    /**
     * 订单商品名称集合 (信息载要展示要素, 空名过滤)
     *
     * @param order 交易单
     * @return 商品名列表, 无返回空列表
     */
    private List<String> spuNames(OrderRes order) {
        if (CollUtil.isEmpty(order.getSpuInfoList())) {
            return List.of();
        }
        return order.getSpuInfoList().stream()
                .filter(spu -> spu != null && StrUtil.isNotBlank(spu.getName()))
                .map(spu -> spu.getName())
                .toList();
    }

    /**
     * 现算消费画像入快照 portrait 子对象 (D13: 组装时点定格, 画像变化不回写存量存证)
     *
     * <p>口径: 回查该会员在本门店支付成功后仍有效的订单, 消费订单数=未退款订单数
     * (退款标记近似按全额退款处理), 复购状态=订单数>1, 净消费=实付合计,
     * 客单价=净消费÷订单数, 常购类目=下单最多 SPU 的一级类目 (同数按最新支付时间);
     * 任一环节失败整体跳过画像键, log.warn 留痕</p>
     *
     * @param subject 快照 JSON (已含订单顶层要素)
     * @param order   交易单
     */
    private void fillPortrait(JSONObject subject, OrderRes order) {
        Long memberId = order.getMemberId();
        if (memberId == null) {
            return;
        }
        try {
            JSONObject portrait = new JSONObject();
            portrait.set("memberId", memberId);
            fillMemberInfo(portrait, memberId);
            List<OrderVO> orders = listPaidOrders(memberId, order.getStoreId());
            List<OrderVO> validOrders = orders.stream()
                    .filter(o -> o != null && o.getRefund() != CommonEnum.YesOrNo.YES)
                    .toList();
            int consumeOrderCount = validOrders.size();
            Money netAmount = Money.ZERO;
            LocalDateTime latestPayTime = null;
            for (OrderVO o : validOrders) {
                if (o.getAmount() != null && o.getAmount().getPayAmount() != null
                        && !o.getAmount().getPayAmount().isNull()) {
                    netAmount = netAmount.add(o.getAmount().getPayAmount());
                }
                if (o.getPayTime() != null && (latestPayTime == null || o.getPayTime().isAfter(latestPayTime))) {
                    latestPayTime = o.getPayTime();
                }
            }
            portrait.set("consumeOrderCount", consumeOrderCount);
            portrait.set("rebuy", consumeOrderCount > 1);
            portrait.set("netAmount", netAmount.toString());
            portrait.set("avgAmount", consumeOrderCount > 0 ? netAmount.divide(consumeOrderCount).toString() : null);
            portrait.set("latestConsumeTime", latestPayTime == null ? null : latestPayTime.toString());
            portrait.set("favoriteCategory", favoriteCategory(order, validOrders));
            subject.set("portrait", portrait);
        } catch (Exception e) {
            log.warn("消费画像现算失败, 快照画像按缺失展示, orderId : {}, memberId : {}", order.getId(), memberId);
        }
    }

    /**
     * 补会员展示信息 (昵称/头像/性别, 查询失败跳过)
     *
     * @param portrait 画像 JSON
     * @param memberId 会员 id
     */
    private void fillMemberInfo(JSONObject portrait, Long memberId) {
        MemberVO member = userQueryService.memberVO(memberId);
        if (member == null) {
            return;
        }
        portrait.set("head", member.getHead());
        portrait.set("nickname", StrUtil.blankToDefault(member.getNickname(), member.getName()));
        portrait.set("gender", member.getGender() == null ? null : member.getGender().name());
    }

    /**
     * 回查会员本门店支付成功订单 (分页循环拉全, 封顶防御)
     *
     * @param memberId 会员 id
     * @param storeId  门店 id
     * @return 支付成功订单列表, 查询失败返回空列表
     */
    private List<OrderVO> listPaidOrders(Long memberId, Long storeId) {
        List<OrderVO> orders = new ArrayList<>();
        for (int pageNo = 1; pageNo <= PORTRAIT_MAX_PAGE; pageNo++) {
            OrderQuery query = new OrderQuery();
            query.setMemberIdList(List.of(memberId));
            query.setStoreId(storeId);
            query.setOrderStateList(PAID_STATES);
            query.setPageNo(pageNo);
            query.setPageSize(PORTRAIT_PAGE_SIZE);
            Page<OrderVO> page = orderQueryService.orderVOList(query);
            if (page == null || CollUtil.isEmpty(page.getRecords())) {
                break;
            }
            orders.addAll(page.getRecords());
            if (page.getRecords().size() < PORTRAIT_PAGE_SIZE) {
                break;
            }
        }
        return orders;
    }

    /**
     * 常购类目名 (下单最多 SPU 的一级类目, 同数按最新支付时间; 类目翻译失败返回 null)
     *
     * @param order        当前交易单
     * @param validOrders  有效消费订单
     * @return 一级类目名称, 无法解析返回 null
     */
    private String favoriteCategory(OrderRes order, List<OrderVO> validOrders) {
        Long topSpuId = topSpuId(order, validOrders);
        if (topSpuId == null) {
            return null;
        }
        Map<Long, CategoryLayerVO> categoryMap = SubjectCategorySupport.loadMap(spuCategoryService);
        SpuVO spu = goodsQueryService.spuVO(topSpuId);
        if (spu == null) {
            return null;
        }
        return SubjectCategorySupport.topName(categoryMap, spu.getCategoryId());
    }

    /**
     * 定位下单最多的 SPU (订单数倒序, 同数取最新支付时间; SPU 缺失回退当前订单 SPU)
     *
     * @param order        当前交易单
     * @param validOrders  有效消费订单
     * @return SPU id, 无法定位返回当前交易单 SPU
     */
    private Long topSpuId(OrderRes order, List<OrderVO> validOrders) {
        Map<Long, LocalDateTime> latestBySpu = new LinkedHashMap<>();
        Map<Long, Integer> countBySpu = new LinkedHashMap<>();
        for (OrderVO o : validOrders) {
            Long spuId = o.getSpuId();
            if (spuId == null) {
                continue;
            }
            countBySpu.merge(spuId, 1, Integer::sum);
            if (o.getPayTime() != null) {
                latestBySpu.merge(spuId, o.getPayTime(), (a, b) ->
                        a != null && a.isAfter(b) ? a : b);
            }
        }
        return countBySpu.entrySet().stream()
                .max(Comparator.<Map.Entry<Long, Integer>>comparingInt(Map.Entry::getValue)
                        .thenComparing(entry -> latestBySpu.getOrDefault(entry.getKey(), LocalDateTime.MIN),
                                Comparator.naturalOrder()))
                .map(Map.Entry::getKey)
                .orElse(order.getSpuId());
    }

    /**
     * 角色归属定位: 供应商/渠道商/客户按交易单各归属字段 (缺归属返回 null 由 assemble 跳过)
     */
    private Long accountIdOf(OrderRes order, PurseEnum.User role) {
        return switch (role) {
            case SUPPLIER -> order.getSupplierId();
            case CHANNEL, MMT_CHANNEL -> order.getChannelId();
            case MEMBER -> order.getMemberId();
        };
    }
}

