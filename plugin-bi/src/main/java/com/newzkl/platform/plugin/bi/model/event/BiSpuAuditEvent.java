package com.newzkl.platform.plugin.bi.model.event;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.io.Serializable;
import java.time.LocalDateTime;

/**
 * SPU 审核事件
 *
 * <p>BI 侧镜像 goods 域的 {@code SpuAuditEvent}, 只保留统计需要的字段, 按字段名反序列化；
 * 提交/通过/拒绝/终止四个 tag 共用本负载, 动作由 tag 区分</p>
 */
@Data
@AllArgsConstructor
@NoArgsConstructor
public class BiSpuAuditEvent implements Serializable {

    /**
     * SPU 主键
     */
    private Long spuId;

    /**
     * 供应商账号(归属主体)
     * @ext 由生产方随事件携带, 消费侧据此归集到该主体的宽表行, 不再反查商品域
     */
    private Long accountId;

    /**
     * 审核后状态
     * @ext 取值见 AuditEnum.State#getCode: 1 待审核 / 2 通过 / 3 未通过 / 4 终止
     */
    private Integer auditState;

    /**
     * 业务真实发生时间(由生产方携带)
     */
    private LocalDateTime occurredAt;
}
