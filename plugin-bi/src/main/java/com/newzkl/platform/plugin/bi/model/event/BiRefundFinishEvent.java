package com.newzkl.platform.plugin.bi.model.event;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.io.Serializable;
import java.time.LocalDateTime;

/**
 * 售后结束事件
 *
 * <p>BI 侧镜像 order 域的 {@code RefundFinishEvent}, 只保留统计需要的字段, 按字段名反序列化。
 * 生产端只在售后单进入**终态**时投递(已完成/已拒绝/已关闭), 语义 = 该供应商「进行中售后单」-1</p>
 */
@Data
@AllArgsConstructor
@NoArgsConstructor
public class BiRefundFinishEvent implements Serializable {

    /**
     * 售后单主键
     */
    private Long refundId;

    /**
     * 订单主键
     */
    private Long orderId;

    /**
     * 归属供应商账号
     * @ext 取自 refund.supplier_id, 消费侧据此归集到该主体的宽表行, 不再反查订单域
     */
    private Long supplierId;

    /**
     * 终态 code(消费侧只做 -1, 该字段供排查"因何结束")
     * @ext 取值表 {@code RefundEnum.State}: 10 已完成 / -2 已拒绝 / -4 已关闭
     */
    private Integer refundState;

    /**
     * 业务真实发生时间(进入终态时刻, 由生产方携带)
     */
    private LocalDateTime occurredAt;
}
