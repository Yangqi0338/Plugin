package com.newzkl.platform.plugin.bi.model.event;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.io.Serializable;
import java.time.LocalDateTime;

/**
 * 供货商品销售事件(售出 / 退款共用负载)
 *
 * <p>BI 侧镜像 order 域的 {@code SupplyGoodsSoldEvent}, 只保留统计需要的字段, 按字段名反序列化。
 * 两个 tag 共用本负载: {@code order:supply:sold}(+) / {@code order:supply:sold-refund}(-)；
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
     * 订单主键(售出事件填, 事实单据 = 订单)
     * @ext 退款事件为 null; 早期生产方消息无此字段, 反序列化为 null
     */
    private Long orderId;

    /**
     * 售后单主键(退款事件填, 事实单据 = 售后单)
     * @ext 售出事件为 null; 早期生产方消息无此字段, 反序列化为 null
     */
    private Long refundId;

    /**
     * 件数(正数; 方向由 tag 决定)
     */
    private Integer count;

    /**
     * 供货额(分, 正数; 消费侧 movePointLeft(2) 换算为元)
     */
    private Long salesCent;

    /**
     * 业务真实发生时间(支付成功时刻 / 退款通过时刻, 由生产方携带)
     */
    private LocalDateTime occurredAt;
}
