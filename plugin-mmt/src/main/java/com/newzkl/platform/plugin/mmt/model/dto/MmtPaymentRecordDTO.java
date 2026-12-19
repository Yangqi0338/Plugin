package com.newzkl.platform.plugin.mmt.model.dto;

import com.newzkl.platform.base.common.core.model.money.Money;
import com.newzkl.platform.base.common.ddd.model.enums.finance.PaymentEnum;
import lombok.Data;

import java.time.LocalDateTime;

/**
 * MMT 支付记录行数据
 */
@Data
public class MmtPaymentRecordDTO {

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
