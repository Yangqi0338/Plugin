package com.newzkl.platform.plugin.activity.model.res;

import com.newzkl.platform.base.common.core.model.money.Money;
import lombok.Data;

import java.time.LocalDateTime;

/**
 * CCI 月账单订单明细出参
 *
 * <p>账单操作列跳转的订单行, 数据真源 = 订单关联表支付快照, 下单人昵称经 biz-auth 端口按页补齐</p>
 *
 * @author noah
 */
@Data
public class CciBillOrderRes {

    /**
     * 订单ID
     */
    private Long orderId;

    /**
     * 订单号
     * @ext 支付事件绑定时冗余落关联表
     */
    private String orderNo;

    /**
     * 下单人账号ID
     */
    private Long reporterAccountId;

    /**
     * 下单人昵称
     * @ext 账号查不到时留空
     */
    private String nickname;

    /**
     * 订单商品金额
     * @ext 月营收口径 (订单 goods_amount)
     */
    private Money goodsAmount;

    /**
     * 组合支付总金额
     * @ext 订单应付总额快照 (三方 + CCI + 余额实付)
     */
    private Money payAmount;

    /**
     * 支付时间
     * @ext 关联表创建时间 (支付成功事件绑定落表时刻)
     */
    private LocalDateTime createTime;
}
