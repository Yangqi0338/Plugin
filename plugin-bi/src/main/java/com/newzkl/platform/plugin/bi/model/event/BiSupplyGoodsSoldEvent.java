package com.newzkl.platform.plugin.bi.model.event;

import com.newzkl.platform.base.common.core.model.money.Money;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.io.Serializable;
import java.time.LocalDateTime;

/**
 * 供货商品退款事件(BI 侧镜像)
 *
 * <p>BI 侧镜像 order 域的 {@code SupplyGoodsSoldEvent}, 按字段名反序列化。消费 {@code order:supply:sold-refund}:
 * 粒度 = 供应商 × SPU, 件数与供货额均由生产端聚合为正数, 负号由消费侧按 tag 施加</p>
 */
@Data
@AllArgsConstructor
@NoArgsConstructor
public class BiSupplyGoodsSoldEvent implements Serializable {

    /**
     * 归属供应商账号
     */
    private Long supplierId;

    /**
     * 商品(SPU)主键
     */
    private Long spuId;

    /**
     * 订单主键
     * @ext 退款事件为 null, 反序列化为 null
     */
    private Long orderId;

    /**
     * 售后单主键(事实单据 = 售后单)
     */
    private Long refundId;

    /**
     * 件数(正数; 方向由 tag 决定)
     */
    private Integer count;

    /** 供货额(正数; 生产方负载为 Money, 反序列化按元解读)
     */
    private Money salesAmount;

    /**
     * 业务真实发生时间(退款通过时刻, 由生产方携带)
     */
    private LocalDateTime occurredAt;
}