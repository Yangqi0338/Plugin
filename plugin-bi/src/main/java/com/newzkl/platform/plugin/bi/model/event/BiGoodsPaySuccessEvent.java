package com.newzkl.platform.plugin.bi.model.event;

import com.newzkl.platform.base.common.core.model.money.Money;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.io.Serializable;
import java.time.LocalDateTime;

/**
 * 商品订单支付成功事件
 * @ext 仅商品订单触发(GOODS_ORDER_PAY_SUCCESS), 含商品维度明细
 */
@Data
@AllArgsConstructor
@NoArgsConstructor
public class BiGoodsPaySuccessEvent implements Serializable {

    /** 订单ID */
    private Long orderId;

    /** 用户ID */
    private Long userId;

    /** 门店ID */
    private Long storeId;

    /** 商品ID */
    private Long goodsId;

    /** 支付金额
     * @ext 生产方负载为元数值, 反序列化按元解读
     */
    private Money amount;

    /** 归属渠道商账号(该订单的渠道分销来源), 无渠道来源为 null */
    private Long channelId;

    /** 业务真实发生时间(支付成功时刻, 由生产方携带) */
    private LocalDateTime occurredAt;
}
