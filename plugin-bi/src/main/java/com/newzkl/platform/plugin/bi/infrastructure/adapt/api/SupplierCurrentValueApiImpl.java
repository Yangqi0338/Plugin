package com.newzkl.platform.plugin.bi.infrastructure.adapt.api;

import com.newzkl.platform.base.biz.finance.domain.purse.service.AccountPurseDomain;
import com.newzkl.platform.base.biz.finance.model.purse.req.AccountPurseQuery;
import com.newzkl.platform.base.biz.finance.model.purse.vo.AccountPurseVO;
import com.newzkl.platform.base.biz.goods.domain.spu.repository.SpuRepository;
import com.newzkl.platform.base.biz.goods.model.goods.dto.spu.SpuDTO;
import com.newzkl.platform.base.biz.goods.model.goods.query.SpuQuery;
import com.newzkl.platform.base.biz.market.domain.adapt.repository.GoodsRelationRepository;
import com.newzkl.platform.base.biz.market.model.dto.relation.MarketRelationQuery;
import com.newzkl.platform.base.biz.market.model.dto.relation.MarketGoodsRelationDTO;
import com.newzkl.platform.base.biz.order.domain.adapt.repository.OrderRepository;
import com.newzkl.platform.base.biz.order.domain.adapt.repository.RefundRepository;
import com.newzkl.platform.base.biz.order.model.dto.OrderDTO;
import com.newzkl.platform.base.biz.order.model.dto.SkuOrderDTO;
import com.newzkl.platform.base.biz.order.model.req.query.OrderQuery;
import com.newzkl.platform.base.biz.order.model.req.query.RefundQuery;
import com.newzkl.platform.base.biz.store.domain.adapt.repository.StoreGoodsRepository;
import com.newzkl.platform.base.biz.store.model.query.StoreGoodsQuery;
import com.newzkl.platform.base.common.core.model.money.Money;
import com.newzkl.platform.base.common.ddd.model.enums.audit.AuditEnum;
import com.newzkl.platform.base.common.ddd.model.enums.finance.PurseEnum;
import com.newzkl.platform.base.common.ddd.model.enums.goods.GoodsRelationEnum;
import com.newzkl.platform.base.common.ddd.model.enums.order.OrderEnum;
import com.newzkl.platform.base.common.ddd.model.enums.order.RefundEnum;
import com.newzkl.platform.plugin.bi.domain.adapt.api.SupplierCurrentValueApi;
import com.newzkl.platform.plugin.bi.model.dto.SupplierCurrentValueInfo;
import com.newzkl.platform.plugin.bi.model.dto.SupplierTodoCountInfo;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

/**
 * 供应商当前值出站端口实现
 *
 * <p>直查订单/售后/商品/铺货/钱包事实表, 不做 ±1 事件维护</p>
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class SupplierCurrentValueApiImpl implements SupplierCurrentValueApi {

    private final OrderRepository orderRepository;

    private final RefundRepository refundRepository;

    private final SpuRepository spuRepository;

    private final GoodsRelationRepository goodsRelationRepository;

    private final StoreGoodsRepository storeGoodsRepository;

    private final AccountPurseDomain accountPurseDomain;

    @Override
    public SupplierTodoCountInfo todo(Long supplierId) {
        SupplierTodoCountInfo info = new SupplierTodoCountInfo();
        if (supplierId == null) {
            return info;
        }
        info.setWaitDeliveryCount(countOrders(supplierId,
                List.of(OrderEnum.State.WAIT_DELIVER)));
        info.setNearTimeoutCount(countNearTimeoutOrders(supplierId));
        info.setPendingAfterSaleCount(countRefunds(supplierId));
        // 经营待办/违规/库存事实源未接入, 按产品确认项返回 0
        log.warn("[BI][supplier] 经营待办/违规/库存紧张/售罄事实源未接入, 当前值返回 0: supplierId={}",
                supplierId);
        return info;
    }

    @Override
    public SupplierCurrentValueInfo current(Long supplierId) {
        SupplierCurrentValueInfo info = new SupplierCurrentValueInfo();
        if (supplierId == null) {
            return info;
        }
        info.setOnShelfSkuCount(Math.toIntExact(spuRepository.countOnShelfSku(supplierId)));
        SpuQuery auditQuery = new SpuQuery();
        auditQuery.setAccountId(supplierId);
        auditQuery.setAuditState(AuditEnum.State.AUDITING);
        info.setPendingAuditSkuCount(Math.toIntExact(spuRepository.countSpu(auditQuery)));

        List<Long> spuIds = supplierSpuIds(supplierId);
        if (!spuIds.isEmpty()) {
            info.setDistributedMarketCount(countDistributedMarkets(spuIds));
            info.setCoveredChannelCount(countCoveredChannels(spuIds));
        }

        AccountPurseVO promise = queryPurse(supplierId, PurseEnum.Type.PROMISE);
        info.setDepositAmount(promise == null || promise.getAmount() == null ? Money.ZERO : promise.getAmount());
        AccountPurseVO seat = queryPurse(supplierId, PurseEnum.Type.GOODS_SEAT);
        int total = seat == null || seat.getTotalAmount() == null ? 0
                : Math.toIntExact(seat.getTotalAmount().getCent());
        int left = seat == null || seat.getAmount() == null ? 0
                : Math.toIntExact(seat.getAmount().getCent());
        info.setSeatTotal(total);
        info.setSeatUsed(Math.max(0, total - left));
        return info;
    }

    private int countOrders(Long supplierId, List<OrderEnum.State> states) {
        OrderQuery query = new OrderQuery();
        query.setSupplierId(supplierId);
        query.setOrderStateList(states);
        Integer count = orderRepository.orderCount(query);
        return count == null ? 0 : count;
    }

    private int countRefunds(Long supplierId) {
        RefundQuery query = new RefundQuery();
        query.setSupplierId(supplierId);
        query.setRefundStateList(List.copyOf(RefundEnum.State.getRefundingStates()));
        Integer count = refundRepository.countRefund(query);
        return count == null ? 0 : count;
    }

    /**
     * 统计即将超时订单数
     *
     * <p>按 SKU 订单的 SPU 最大发货天数计算最晚发货时间(支付时间 + maxDeliverDay),
     * 尚未全部发货且距最晚发货时间不足 24 小时的订单计 1; 已超时订单同样计入</p>
     */
    private int countNearTimeoutOrders(Long supplierId) {
        OrderQuery orderQuery = new OrderQuery();
        orderQuery.setSupplierId(supplierId);
        orderQuery.setOrderStateList(List.of(OrderEnum.State.WAIT_DELIVER));
        List<OrderDTO> orders = orderRepository.orderList(orderQuery).getRecords();
        if (orders == null || orders.isEmpty()) {
            return 0;
        }
        Map<String, LocalDateTime> payTimeByOrder = new HashMap<>();
        for (OrderDTO order : orders) {
            if (order.getOrderNo() != null && order.getPayTime() != null) {
                payTimeByOrder.put(order.getOrderNo(), order.getPayTime());
            }
        }
        if (payTimeByOrder.isEmpty()) {
            return 0;
        }

        List<SkuOrderDTO> skuOrders = orderRepository.skuOrderListByOrderNos(
                new ArrayList<>(payTimeByOrder.keySet()));
        if (skuOrders == null || skuOrders.isEmpty()) {
            return 0;
        }
        List<Long> spuIds = new ArrayList<>();
        for (SkuOrderDTO skuOrder : skuOrders) {
            if (skuOrder.getSpuId() != null) {
                spuIds.add(skuOrder.getSpuId());
            }
        }
        if (spuIds.isEmpty()) {
            return 0;
        }
        SpuQuery spuQuery = new SpuQuery();
        spuQuery.setIdList(spuIds.stream().distinct().toList());
        spuQuery.resetQueryList();
        Map<Long, Integer> maxDeliverDayBySpu = new HashMap<>();
        for (SpuDTO spu : spuRepository.listSelect(spuQuery)) {
            if (spu.getId() != null && spu.getMaxDeliverDay() != null) {
                maxDeliverDayBySpu.put(spu.getId(), spu.getMaxDeliverDay());
            }
        }

        LocalDateTime nearTimeoutLine = LocalDateTime.now().plusHours(24);
        Set<String> nearTimeoutOrders = new HashSet<>();
        for (SkuOrderDTO skuOrder : skuOrders) {
            LocalDateTime payTime = payTimeByOrder.get(skuOrder.getOrderNo());
            Integer maxDeliverDay = maxDeliverDayBySpu.get(skuOrder.getSpuId());
            if (payTime == null || maxDeliverDay == null || fullyDelivered(skuOrder)
                    || OrderEnum.State.CLOSE == skuOrder.getOrderState()) {
                continue;
            }
            if (payTime.plusDays(maxDeliverDay).isBefore(nearTimeoutLine)) {
                nearTimeoutOrders.add(skuOrder.getOrderNo());
            }
        }
        return nearTimeoutOrders.size();
    }

    private boolean fullyDelivered(SkuOrderDTO skuOrder) {
        return skuOrder.getCount() != null && skuOrder.getDeliverCount() != null
                && skuOrder.getDeliverCount() >= skuOrder.getCount();
    }

    private List<Long> supplierSpuIds(Long supplierId) {
        SpuQuery query = new SpuQuery();
        query.setAccountId(supplierId);
        return spuRepository.listSelect(query).stream()
                .map(spu -> spu.getId())
                .filter(id -> id != null)
                .toList();
    }

    private int countDistributedMarkets(List<Long> spuIds) {
        MarketRelationQuery query = new MarketRelationQuery();
        query.setTargetIdList(spuIds);
        query.setRelationType(GoodsRelationEnum.GoodsRelation.MARKET_GOODS);
        List<MarketGoodsRelationDTO> relations = goodsRelationRepository.queryGoodsRelationListByDTO(query);
        if (relations == null || relations.isEmpty()) {
            return 0;
        }
        Set<Long> marketIds = new HashSet<>();
        for (MarketGoodsRelationDTO relation : relations) {
            if (relation.getMarketId() != null) {
                marketIds.add(relation.getMarketId());
            }
        }
        return marketIds.size();
    }

    private int countCoveredChannels(List<Long> spuIds) {
        StoreGoodsQuery query = new StoreGoodsQuery();
        query.setSpuIdList(spuIds);
        List<com.newzkl.platform.base.biz.store.model.dto.StoreGoodsDTO> goodsList =
                storeGoodsRepository.queryDistributionsList(query);
        if (goodsList == null || goodsList.isEmpty()) {
            return 0;
        }
        Set<Long> channelIds = new HashSet<>();
        goodsList.forEach(goods -> {
            if (goods.getChannelId() != null) {
                channelIds.add(goods.getChannelId());
            }
        });
        return channelIds.size();
    }

    private AccountPurseVO queryPurse(Long supplierId, PurseEnum.Type type) {
        AccountPurseQuery query = new AccountPurseQuery();
        query.setAccountId(supplierId);
        query.setAccountType(PurseEnum.User.SUPPLIER);
        query.setPurseType(type);
        query.resetQueryList();
        List<AccountPurseVO> list = accountPurseDomain.queryAccountPurse(query);
        return list == null || list.isEmpty() ? null : list.getFirst();
    }
}
