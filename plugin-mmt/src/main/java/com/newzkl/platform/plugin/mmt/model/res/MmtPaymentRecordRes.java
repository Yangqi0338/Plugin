package com.newzkl.platform.plugin.mmt.model.res;

import com.newzkl.platform.base.common.core.model.money.Money;
import com.newzkl.platform.base.common.ddd.model.enums.finance.PaymentEnum;
import lombok.Data;

import java.time.LocalDateTime;

/**
 * MMT 全量支付记录分页行
 */
@Data
public class MmtPaymentRecordRes {

    /**
     * 客户id
     */
    private Long accountId;

    /**
     * 客户名称
     */
    private String accountName;

    /**
     * 客户头像
     */
    private String accountHead;

    /**
     * 订单号
     */
    private String orderNo;

    /**
     * 交易单号
     */
    private String tradeNo;

    /**
     * 支付金额
     */
    private Money payAmount;

    /**
     * 支付状态
     */
    private PaymentEnum.PayState payState;

    /**
     * 支付时间
     */
    private LocalDateTime payTime;

    /**
     * 商品席位套餐名称
     */
    private String packageName;
}
