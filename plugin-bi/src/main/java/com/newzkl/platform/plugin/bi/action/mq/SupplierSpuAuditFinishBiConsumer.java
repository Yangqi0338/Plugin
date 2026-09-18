package com.newzkl.platform.plugin.bi.action.mq;

import com.newzkl.platform.base.common.core.mq.infrastructure.annotation.MQConsumer;
import com.newzkl.platform.base.common.core.mq.infrastructure.consumer.AbstractMessageMQPushConsumer;
import com.newzkl.platform.base.common.core.mq.model.constant.MQ;
import com.newzkl.platform.base.common.ddd.model.enums.account.AccountEnum;
import com.newzkl.platform.plugin.bi.domain.service.AdminEventDomain;
import com.newzkl.platform.plugin.bi.domain.service.SupplierEventDomain;
import com.newzkl.platform.plugin.bi.model.event.BiSpuAuditEvent;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;

import java.util.Map;

/**
 * SPU 审核完成消费者(供应商 + admin 共用同一消费组)
 *
 * <p>同一 MQ tag 在 BI 只允许一个消费组: 通过/拒绝/终止 三 tag 由本消费组统一订阅,
 * 共用同一负载 {@link BiSpuAuditEvent}。三条增量落点:</p>
 * <ul>
 *   <li>供应商「待审核工单」-1: 通过/拒绝/终止 三 tag 一致, 均写 {@code SupplierEventDomain.onSpuAuditFinished};</li>
 *   <li>admin「新增商品数」+1: 仅审核通过(负载 {@code auditState}=2, 见 BiSpuAuditEvent @ext)写
 *       {@code AdminEventDomain.onSpuAuditPass}, 该 tag 与上者同源复用, 不再另建消费组。</li>
 * </ul>
 */
@Slf4j
@MQConsumer(consumerGroup = MQ.Tag.GOODS_SPU_AUDIT_FINISH_BI_MESSAGE,
        tag = {MQ.Tag.GOODS_SPU_AUDIT_PASS, MQ.Tag.GOODS_SPU_AUDIT_REFUSE, MQ.Tag.GOODS_SPU_AUDIT_STOP})
public class SupplierSpuAuditFinishBiConsumer extends AbstractMessageMQPushConsumer<BiSpuAuditEvent> {

    /** 审核通过(AuditEnum.State code, 见 BiSpuAuditEvent#auditState @ext) */
    private static final int AUDIT_STATE_PASS = 2;

    @Autowired
    private SupplierEventDomain supplierEventDomain;

    @Autowired
    private AdminEventDomain adminEventDomain;

    @Override
    public void remoteProcess(BiSpuAuditEvent message, Map<String, Object> extMap) {
        log.info("[BI] SPU 审核完成消费, accountId: {}, spuId: {}, auditState: {}",
                message.getAccountId(), message.getSpuId(), message.getAuditState());
        String eventId = BiMessageExtUtils.eventId(extMap);
        // 供应商「待审核工单」-1 (三个终态 tag 均执行)
        try {
            supplierEventDomain.onSpuAuditFinished(message.getAccountId(), message.getSpuId(),
                    message.getOccurredAt(), eventId);
        } catch (Exception e) {
            log.error("[BI] 供应商待审核工单 -1 处理失败, spuId={}", message.getSpuId(), e);
        }
        // 审核通过 → admin 新增商品数 +1(仅增不减); 与上者相互独立, 互不影响
        try {
            if (message.getAuditState() != null && message.getAuditState() == AUDIT_STATE_PASS) {
                adminEventDomain.onSpuAuditPass(AccountEnum.Client.ADMIN, message.getSpuId(),
                        message.getOccurredAt(), eventId);
            }
        } catch (Exception e) {
            log.error("[BI] admin 新增商品数 +1 处理失败, spuId={}, auditState={}",
                    message.getSpuId(), message.getAuditState(), e);
        }
    }
}