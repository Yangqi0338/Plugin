package com.newzkl.platform.plugin.bi.action.mq;

import com.newzkl.platform.base.common.core.mq.infrastructure.annotation.MQConsumer;
import com.newzkl.platform.base.common.core.mq.infrastructure.consumer.AbstractMessageMQPushConsumer;
import com.newzkl.platform.base.common.core.mq.model.constant.MQ;
import com.newzkl.platform.base.common.ddd.model.enums.account.AccountEnum;
import com.newzkl.platform.plugin.bi.domain.service.AdminEventDomain;
import com.newzkl.platform.plugin.bi.model.event.BiSpuAuditEvent;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;

import java.util.Map;

/**
 * 商品审核完成统计消费者
 *
 * <p>同一 MQ tag 在 BI 只允许一个消费组: 通过/拒绝/终止 三 tag 由本消费组统一订阅,
 * 共用同一负载 {@link BiSpuAuditEvent}，仅审核通过时更新平台新增商品数</p>
 */
@Slf4j
@MQConsumer(consumerGroup = MQ.Tag.GOODS_SPU_AUDIT_FINISH_BI_MESSAGE,
        tag = {MQ.Tag.GOODS_SPU_AUDIT_PASS, MQ.Tag.GOODS_SPU_AUDIT_REFUSE, MQ.Tag.GOODS_SPU_AUDIT_STOP})
public class SupplierSpuAuditFinishBiConsumer extends AbstractMessageMQPushConsumer<BiSpuAuditEvent> {

    /**
     * 审核通过状态编码
     */
    private static final int AUDIT_STATE_PASS = 2;

    @Autowired
    private AdminEventDomain adminEventDomain;

    @Override
    public void remoteProcess(BiSpuAuditEvent message, Map<String, Object> extMap) {
        log.info("[BI] SPU 审核完成消费, accountId: {}, spuId: {}, auditState: {}",
                message.getAccountId(), message.getSpuId(), message.getAuditState());
        String eventId = BiMessageExtUtils.eventId(extMap);
        if (message.getAuditState() != null && message.getAuditState() == AUDIT_STATE_PASS) {
            adminEventDomain.onSpuAuditPass(AccountEnum.Client.ADMIN, message.getSpuId(),
                    message.getOccurredAt(), eventId);
        }
    }
}
