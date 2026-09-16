package com.newzkl.platform.plugin.audit.model.event;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.io.Serializable;
import java.time.LocalDateTime;

/**
 * SPU 变更工单事件
 *
 * <p>两个 tag 共用一个负载(方向相反靠 tag 区分, 下游算法分别是 +1 / -1):
 * ① {@code audit:worktable:submit} 工单提交 → 该供应商「待审核工单」+1;
 * ② {@code audit:worktable:finish} 工单审核终结(通过/拒绝/停止) → -1。</p>
 *
 * <p>工单主数据在 plugin-audit({@code spu_work_table}), 归属账号就是工单申请人
 * {@code accountId}(提交时取当前登录账号), BI 侧据此归集, 无需反查商品域</p>
 *
 * @author KC
 */
@Data
@AllArgsConstructor
@NoArgsConstructor
public class SpuWorkTableEvent implements Serializable {

    /**
     * 工单主键
     */
    private Long workTableId;

    /**
     * SPU 主键
     */
    private Long spuId;

    /**
     * 归属供应商账号(工单申请人账号)
     */
    private Long accountId;

    /**
     * 工单审核态 code
     * @ext 取值表 {@code AuditEnum.State}: 1 待审核(提交事件) / 2 通过 / 3 未通过 / 4 终止(终结事件)
     */
    private Integer auditState;

    /**
     * 业务真实发生时间(提交时刻 / 审核终结时刻, 由生产方携带)
     */
    private LocalDateTime occurredAt;
}
