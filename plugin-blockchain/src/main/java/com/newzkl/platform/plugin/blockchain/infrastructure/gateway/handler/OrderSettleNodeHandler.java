package com.newzkl.platform.plugin.blockchain.infrastructure.gateway.handler;

import cn.hutool.core.collection.CollUtil;
import cn.hutool.core.util.StrUtil;
import cn.hutool.json.JSONObject;
import com.newzkl.platform.base.biz.order.application.service.QueryService;
import com.newzkl.platform.base.biz.order.model.dto.SettleOrder;
import com.newzkl.platform.base.common.core.model.money.Money;
import com.newzkl.platform.plugin.blockchain.model.dto.BlockEvidenceDTO;
import com.newzkl.platform.base.common.ddd.model.enums.blockchain.BlockchainEnum.BizType;
import com.newzkl.platform.base.common.ddd.model.enums.finance.PurseEnum;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * 结算打款完成上链节点
 *
 * <p>结算单与订单为 1:N (settle_order 行粒度=订单×SPU×供应商), 本节点按交易单号聚合拆条:
 * 一订单一条存证, bizGroupNo=该订单交易单号, bizNo 保持结算单主键; 同订单多 SPU 行合并金额,
 * 售后反向行同单合并。聚合后无订单归属的行不产生存证</p>
 *
 * @author noah
 */
@Slf4j
@Component
public class OrderSettleNodeHandler extends AbstractEvidenceNodeHandler {

    /**
     * 订单查询服务
     */
    private final QueryService orderQueryService;

    public OrderSettleNodeHandler(QueryService orderQueryService) {
        super(BizType.ORDER_SETTLE, "settleRecordId");
        this.orderQueryService = orderQueryService;
    }

    @Override
    protected List<BlockEvidenceDTO> assemble(String bizNo, JSONObject payload) {
        List<SettleOrder> settleOrders = orderQueryService.settleOrderListByRecord(Long.parseLong(bizNo));
        if (CollUtil.isEmpty(settleOrders)) {
            log.warn("结算单无订单维度明细, 不产生存证记录, event : {}, settleRecordId : {}", bizType().getEvent(),bizNo);
            return List.of();
        }
        Long supplierId = resolveSupplierId(payload, settleOrders);
        if (supplierId == null) {
            log.warn("负载与明细均缺供应商归属, 不产生存证记录, event : {}, settleRecordId : {}", bizType().getEvent(),bizNo);
            return List.of();
        }
        Map<String, Money> settleAmountByOrder = groupSettleAmountByOrder(settleOrders);
        // 业务发生时间: 负载 occurredAt (结算打款完成时点) 优先, 缺失回明细结算完成时刻
        LocalDateTime bizTime = payload.getLocalDateTime("occurredAt", null) != null
                ? payload.getLocalDateTime("occurredAt", null) : settleOrders.get(0).getSettleTime();
        List<BlockEvidenceDTO> records = new ArrayList<>();
        settleAmountByOrder.forEach((orderNo, settleAmount) -> {
            String summary = StrUtil.format("交易单 {} 结算打款完成, 结算金额 {} 元", orderNo, settleAmount);
            String subject = buildSubject(orderNo, settleAmount, supplierId);
            for (PurseEnum.User role : bizType().getChainRoles()) {
                // 结算单据仅供应商归属, 其余角色 (枚举扩展新增时) 无归属跳过
                Long accountId = role == PurseEnum.User.SUPPLIER ? supplierId : null;
                if (accountId == null) {
                    log.info("角色归属缺失, 跳过该角色存证, event : {}, role : {}, orderNo : {}", bizType().getEvent(),role, orderNo);
                    continue;
                }
                BlockEvidenceDTO record = newRecord(role, accountId, summary);
                record.setBizGroupNo(orderNo);
                record.setSubject(subject);
                record.setBizTime(bizTime);
                records.add(record);
            }
        });
        return records;
    }

    /**
     * 构建展示主体快照 (结算结构化字段, 组装时点定格, 供前端自解析)
     *
     * @param orderNo      交易单号
     * @param settleAmount 结算金额 (同订单多行合并值)
     * @param supplierId   供应商 id (发货方标识)
     * @return 快照 JSON: orderNo/settleAmount/supplierId
     */
    private String buildSubject(String orderNo, Money settleAmount, Long supplierId) {
        JSONObject subject = new JSONObject();
        subject.set("orderNo", orderNo);
        if (settleAmount != null) {
            subject.set("settleAmount", settleAmount.toString());
        }
        subject.set("supplierId", supplierId);
        return subject.toString();
    }

    /**
     * 按交易单号聚合各订单应结金额 (同订单多 SPU 行合并, 金额为空行跳过)
     */
    private Map<String, Money> groupSettleAmountByOrder(List<SettleOrder> settleOrders) {
        Map<String, Money> settleAmountByOrder = new LinkedHashMap<>();
        for (SettleOrder settleOrder : settleOrders) {
            if (StrUtil.isBlank(settleOrder.getOrderNo())) {
                log.info("结算行缺交易单号, 跳过该行存证, settleOrderId : {}", settleOrder.getId());
                continue;
            }
            Money settleMoney = settleOrder.getSettleMoney();
            if (settleMoney == null) {
                continue;
            }
            settleAmountByOrder.merge(settleOrder.getOrderNo(), settleMoney, (current, delta) -> current.add(delta));
        }
        return settleAmountByOrder;
    }

    /**
     * 供应商归属定位: 负载 supplierId 优先, 缺失回结算行归属 (结算单为供应商维度单据, 归属恒一致)
     */
    private Long resolveSupplierId(JSONObject payload, List<SettleOrder> settleOrders) {
        Long supplierId = payload.getLong("supplierId");
        return supplierId != null ? supplierId : settleOrders.get(0).getSupplierId();
    }
}
