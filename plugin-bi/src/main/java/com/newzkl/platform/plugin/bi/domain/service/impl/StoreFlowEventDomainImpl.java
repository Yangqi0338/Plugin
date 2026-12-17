package com.newzkl.platform.plugin.bi.domain.service.impl;

import cn.hutool.core.collection.CollUtil;
import cn.hutool.core.util.StrUtil;
import com.newzkl.platform.base.common.ddd.model.enums.account.AccountEnum;
import com.newzkl.platform.base.common.ddd.model.enums.finance.PurseEnum;
import com.newzkl.platform.plugin.bi.domain.service.BiEventWriteDomain;
import com.newzkl.platform.plugin.bi.domain.service.StoreFlowEventDomain;
import com.newzkl.platform.plugin.bi.infrastructure.entity.channel.StoreFlowDO;
import com.newzkl.platform.plugin.bi.model.event.BiBlockchainVerifyEvent;
import com.newzkl.platform.plugin.bi.model.event.BiGoodsCollectEvent;
import com.newzkl.platform.plugin.bi.model.event.BiLogisticsSignedEvent;
import com.newzkl.platform.plugin.bi.model.event.BiOrderDeliveryDoneEvent;
import com.newzkl.platform.plugin.bi.model.event.BiOrderGoodsSoldEvent;
import com.newzkl.platform.plugin.bi.model.event.BiSettleDoneEvent;
import com.newzkl.platform.plugin.bi.model.enums.BiEventType;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import java.time.LocalDateTime;

/**
 * 门店经营数据流 BI 事件领域实现
 *
 * <p>统一写渠道商门店流量宽表, delta 恒 +1; 归属(渠道商/门店)缺失告警跳过不写(生产端契约缺陷, 铁律 2);
 * 结算单跨门店按负载 storeIds fan-out 多行, 同表多行 eventId 追加门店段</p>
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class StoreFlowEventDomainImpl implements StoreFlowEventDomain {

    private final BiEventWriteDomain eventWriteDomain;

    @Override
    public void onCollect(BiGoodsCollectEvent event, String eventId) {
        if (event == null || StrUtil.isBlank(eventId)
                || event.getStoreId() == null || event.getChannelId() == null) {
            log.warn("[BI][store-flow] 收藏事件缺少门店/渠道商归属或事件ID, 跳过: eventId={}, collectId={}",
                    eventId, event == null ? null : event.getCollectId());
            return;
        }
        write(event.getStoreId(), event.getChannelId(), BiEventType.STORE_GOODS_COLLECT,
                str(event.getAccountId()), event.getCollectId(), event.getOccurredAt(), eventId);
    }

    @Override
    public void onOrderPay(BiOrderGoodsSoldEvent event, String eventId) {
        if (event == null || StrUtil.isBlank(eventId)) {
            log.warn("[BI][store-flow] 支付事件缺少事件ID, 跳过");
            return;
        }
        if (event.getStoreId() == null || event.getChannelId() == null) {
            log.warn("[BI][store-flow] 支付事件缺少门店/渠道商归属, 跳过门店维度: eventId={}, orderId={}",
                    eventId, event.getOrderId());
            return;
        }
        write(event.getStoreId(), event.getChannelId(), BiEventType.STORE_ORDER_PAY,
                null, event.getOrderId(), event.getOccurredAt(), eventId);
    }

    @Override
    public void onDeliver(BiOrderDeliveryDoneEvent event, String eventId) {
        if (event == null || StrUtil.isBlank(eventId)) {
            log.warn("[BI][store-flow] 发货完成事件缺少事件ID, 跳过");
            return;
        }
        if (event.getStoreId() == null || event.getChannelId() == null) {
            log.warn("[BI][store-flow] 发货完成事件缺少门店/渠道商归属, 跳过门店维度: eventId={}, orderId={}",
                    eventId, event.getOrderId());
            return;
        }
        write(event.getStoreId(), event.getChannelId(), BiEventType.STORE_FULFILL_DELIVER,
                null, event.getOrderId(), event.getOccurredAt(), eventId);
    }

    @Override
    public void onSigned(BiLogisticsSignedEvent event, String eventId) {
        if (event == null || StrUtil.isBlank(eventId)) {
            log.warn("[BI][store-flow] 物流签收事件缺少事件ID, 跳过");
            return;
        }
        if (event.getStoreId() == null || event.getChannelId() == null) {
            log.warn("[BI][store-flow] 物流签收事件缺少门店/渠道商归属, 跳过门店维度: eventId={}, expressNo={}",
                    eventId, event.getExpressNo());
            return;
        }
        write(event.getStoreId(), event.getChannelId(), BiEventType.STORE_FULFILL_SIGNED,
                null, event.getOrderId(), event.getSignedAt(), eventId);
    }

    @Override
    public void onSettle(BiSettleDoneEvent event, String eventId) {
        if (event == null || StrUtil.isBlank(eventId)) {
            log.warn("[BI][store-flow] 结算事件缺少事件ID, 跳过");
            return;
        }
        if (CollUtil.isEmpty(event.getStoreIds())) {
            log.warn("[BI][store-flow] 结算事件无涉及门店, 跳过门店维度: eventId={}, settleRecordId={}",
                    eventId, event.getSettleRecordId());
            return;
        }
        for (Long storeId : event.getStoreIds().stream().distinct().toList()) {
            write(storeId, event.getSupplierId(), BiEventType.STORE_FULFILL_SETTLE,
                    null, event.getSettleRecordId(), event.getOccurredAt(),
                    eventId + ":store:" + storeId);
        }
    }

    @Override
    public void onVerify(BiBlockchainVerifyEvent event, String eventId) {
        if (event == null || StrUtil.isBlank(eventId)) {
            log.warn("[BI][store-flow] 核验事件缺少事件ID, 跳过");
            return;
        }
        // 门店经营数据流只统计渠道商侧存证核验; 供应商/会员存证不落门店流量宽表
        PurseEnum.User role = PurseEnum.User.getByCode(event.getAccountType());
        if (role != PurseEnum.User.CHANNEL) {
            return;
        }
        write(event.getStoreId(), event.getSupplierId(), BiEventType.STORE_EVIDENCE_VERIFY,
                null, event.getEvidenceId(), event.getOccurredAt(), eventId);
    }

    /**
     * 门店流量宽表统一写入 (delta 恒 +1, 事件语义为计数类故 objectId 仅 UV 类携带)
     */
    private void write(Long storeId, Long channelId, BiEventType flowType, String objectId,
                       Long factId, LocalDateTime occurredAt, String eventId) {
        StoreFlowDO row = new StoreFlowDO();
        row.setStoreId(storeId);
        row.setFlowType(flowType);
        row.setObjectId(objectId);
        row.setCount(1);
        eventWriteDomain.write(row, AccountEnum.Client.CHANNEL, channelId, factId, flowType, occurredAt, eventId);
    }

    private String str(Long value) {
        return value == null ? null : String.valueOf(value);
    }
}
