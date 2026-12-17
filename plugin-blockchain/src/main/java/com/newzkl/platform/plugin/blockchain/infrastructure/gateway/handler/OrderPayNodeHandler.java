package com.newzkl.platform.plugin.blockchain.infrastructure.gateway.handler;

import cn.hutool.core.collection.CollUtil;
import cn.hutool.core.util.StrUtil;
import cn.hutool.json.JSONObject;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.newzkl.platform.base.biz.order.application.service.QueryService;
import com.newzkl.platform.base.biz.order.model.req.query.OrderQuery;
import com.newzkl.platform.base.biz.order.model.vo.OrderRes;
import com.newzkl.platform.plugin.blockchain.model.dto.BlockEvidenceDTO;
import com.newzkl.platform.base.common.ddd.model.enums.blockchain.BlockchainEnum.BizType;
import com.newzkl.platform.base.common.ddd.model.enums.finance.PurseEnum;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

/**
 * 订单支付成功上链节点
 *
 * @author noah
 */
@Slf4j
@Component
public class OrderPayNodeHandler extends AbstractEvidenceNodeHandler {
    /**
     * 订单查询服务
     */
    private final QueryService orderQueryService;

    public OrderPayNodeHandler(QueryService orderQueryService) {
        super(BizType.ORDER_PAY, "orderId");
        this.orderQueryService = orderQueryService;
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
     * @param order 交易单
     * @return 快照 JSON: orderNo/payAmount; 订单号缺失返回 null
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
        return subject.toString();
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
