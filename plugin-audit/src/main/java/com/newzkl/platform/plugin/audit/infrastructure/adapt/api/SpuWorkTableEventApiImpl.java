package com.newzkl.platform.plugin.audit.infrastructure.adapt.api;

import com.newzkl.platform.base.common.core.mq.infrastructure.utils.MQUtil;
import com.newzkl.platform.base.common.core.mq.model.constant.MQ;
import com.newzkl.platform.base.common.ddd.model.enums.audit.AuditEnum;
import com.newzkl.platform.plugin.audit.domain.adapt.api.SpuWorkTableEventApi;
import com.newzkl.platform.plugin.audit.model.event.SpuWorkTableEvent;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;

import java.time.LocalDateTime;

/**
 * SPU 变更工单事件出站端口实现
 *
 * <p>经 {@code MQUtil} 投递(内部落本地消息表 + MQ): 与工单落库同事务, 业务回滚则消息一并回滚;
 * 消费侧幂等由本地消息 CAS + 宽表 {@code uk_event_id} 兜底</p>
 *
 * @author KC
 */
@Slf4j
@Component
public class SpuWorkTableEventApiImpl implements SpuWorkTableEventApi {

    @Override
    public void publishWorkTableSubmit(Long workTableId, Long spuId, Long accountId, LocalDateTime occurredAt) {
        MQUtil.send(MQ.Tag.AUDIT_WORKTABLE_SUBMIT, new SpuWorkTableEvent(workTableId, spuId, accountId,
                AuditEnum.State.AUDITING.getCode(), occurredAt));
        log.info("工单提交事件已投递 tag={} workTableId={} spuId={} accountId={}",
                MQ.Tag.AUDIT_WORKTABLE_SUBMIT, workTableId, spuId, accountId);
    }

    @Override
    public void publishWorkTableFinish(Long workTableId, Long spuId, Long accountId, Integer auditState,
                                      LocalDateTime occurredAt) {
        MQUtil.send(MQ.Tag.AUDIT_WORKTABLE_FINISH,
                new SpuWorkTableEvent(workTableId, spuId, accountId, auditState, occurredAt));
        log.info("工单审核终结事件已投递 tag={} workTableId={} spuId={} accountId={} auditState={}",
                MQ.Tag.AUDIT_WORKTABLE_FINISH, workTableId, spuId, accountId, auditState);
    }
}
