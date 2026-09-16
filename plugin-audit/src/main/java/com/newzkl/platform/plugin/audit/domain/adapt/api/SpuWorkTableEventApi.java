package com.newzkl.platform.plugin.audit.domain.adapt.api;

import java.time.LocalDateTime;

/**
 * SPU 变更工单事件出站端口
 *
 * <p>工单提交与审核终结后各投一条事件, 供 BI 宽表按供应商统计「待审核工单数量」
 * (+1 / -1)。领域层只依赖本端口, MQ 投递细节由 infrastructure 实现承担 ——
 * 与 biz-* 域 {@code LocalMessageApi} 同一模式, 拆服务时只改实现</p>
 *
 * @author KC
 */
public interface SpuWorkTableEventApi {

    /**
     * 工单提交(落库为待审核) → 待审核工单 +1
     *
     * @param workTableId 工单主键
     * @param spuId       SPU 主键
     * @param accountId   归属供应商账号(工单申请人)
     * @param occurredAt  业务真实发生时间(提交时刻)
     */
    void publishWorkTableSubmit(Long workTableId, Long spuId, Long accountId, LocalDateTime occurredAt);

    /**
     * 工单审核终结(通过/拒绝/停止) → 待审核工单 -1
     *
     * @param workTableId 工单主键
     * @param spuId       SPU 主键
     * @param accountId   归属供应商账号(工单申请人)
     * @param auditState  终结态 code({@code AuditEnum.State}: 2/3/4)
     * @param occurredAt  业务真实发生时间(审核终结时刻)
     */
    void publishWorkTableFinish(Long workTableId, Long spuId, Long accountId, Integer auditState,
                                LocalDateTime occurredAt);
}
