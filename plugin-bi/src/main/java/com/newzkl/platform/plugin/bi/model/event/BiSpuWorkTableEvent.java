package com.newzkl.platform.plugin.bi.model.event;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.io.Serializable;
import java.time.LocalDateTime;

/**
 * SPU 变更工单事件
 *
 * <p>BI 侧镜像 plugin-audit 的 {@code SpuWorkTableEvent}, 只保留统计需要的字段, 按字段名反序列化。
 * 两个 tag 共用本负载: 提交 → 该供应商「待审核工单」+1; 审核终结(通过/未通过/终止) → -1。
 * 归属取自工单申请人 {@code accountId}, 消费侧不反查商品域</p>
 */
@Data
@AllArgsConstructor
@NoArgsConstructor
public class BiSpuWorkTableEvent implements Serializable {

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
     * @ext 取值表 {@code AuditEnum.State}: 1 待审核 / 2 通过 / 3 未通过 / 4 终止
     */
    private Integer auditState;

    /**
     * 业务真实发生时间(提交时刻 / 审核终结时刻, 由生产方携带)
     */
    private LocalDateTime occurredAt;
}
