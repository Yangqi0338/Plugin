package com.newzkl.platform.plugin.blockchain.infrastructure.gateway.handler;

import cn.hutool.core.util.StrUtil;
import cn.hutool.json.JSONObject;
import com.newzkl.platform.base.common.core.model.money.Money;
import com.newzkl.platform.base.common.ddd.model.enums.blockchain.BlockchainEnum.BizType;
import com.newzkl.platform.base.common.ddd.model.enums.finance.PurseEnum;
import com.newzkl.platform.plugin.blockchain.model.dto.BlockEvidenceDTO;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

/**
 * 渠道商结算分润入账上链节点 (复用渠道收益事件; 一订单一笔分润, bizNo=订单id 天然幂等)
 *
 * @author noah
 */
@Slf4j
@Component
public class ChannelSettleNodeHandler extends AbstractEvidenceNodeHandler {

    public ChannelSettleNodeHandler() {
        super(BizType.CHANNEL_SETTLE, "orderId");
    }

    @Override
    protected List<BlockEvidenceDTO> assemble(String bizNo, JSONObject payload) {
        // 事件自包含 (accountId/settleOrderNo/amount/occurredAt 由生产方携带), 不回查单据
        Long accountId = payload.getLong("accountId");
        if (accountId == null) {
            log.warn("负载缺渠道商归属, 不产生存证记录, event : {}, orderId : {}", bizType().getEvent(), bizNo);
            return List.of();
        }
        String settleOrderNo = payload.getStr("settleOrderNo");
        Money amount = parseAmount(payload);
        String summary = StrUtil.format("交易单 {} 渠道商结算分润入账, 结算金额 {} 元",
                StrUtil.blankToDefault(settleOrderNo, "-"), amount == null ? "-" : amount.toString());
        LocalDateTime occurredAt = payload.getLocalDateTime("occurredAt", null);
        List<BlockEvidenceDTO> records = new ArrayList<>();
        for (PurseEnum.User role : bizType().getChainRoles()) {
            BlockEvidenceDTO record = newRecord(role, accountId, summary);
            record.setBizGroupNo(StrUtil.isNotBlank(settleOrderNo) ? settleOrderNo : bizNo);
            record.setSubject(buildSubject(payload, settleOrderNo, amount));
            record.setBizTime(occurredAt);
            records.add(record);
        }
        return records;
    }

    /**
     * 解析负载分润金额 (Money 序列化为元字符串; 缺失/不可解析返回 null 不阻断)
     *
     * @param payload 事件负载
     * @return 金额对象, 缺失返回 null
     */
    private Money parseAmount(JSONObject payload) {
        String amountStr = payload.getStr("amount");
        if (StrUtil.isBlank(amountStr)) {
            return null;
        }
        try {
            return Money.of(amountStr);
        } catch (Exception e) {
            log.warn("负载金额解析失败, 摘要按缺失展示, amount : {}", amountStr);
            return null;
        }
    }

    /**
     * 构建展示主体快照 (结算要素: 订单标识 + 分润金额, 组装时点定格)
     *
     * @param payload       事件负载
     * @param settleOrderNo 结算单据标识 (订单号)
     * @param amount        分润金额
     * @return 快照 JSON: orderId/settleOrderNo/amount, 订单标识缺失返回 null
     */
    private String buildSubject(JSONObject payload, String settleOrderNo, Money amount) {
        if (StrUtil.isBlank(settleOrderNo)) {
            return null;
        }
        JSONObject subject = new JSONObject();
        subject.set("orderId", payload.getLong("orderId"));
        subject.set("settleOrderNo", settleOrderNo);
        subject.set("amount", amount == null ? null : amount.toString());
        return subject.toString();
    }
}
