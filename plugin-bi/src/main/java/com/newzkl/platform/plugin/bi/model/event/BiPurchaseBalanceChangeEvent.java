package com.newzkl.platform.plugin.bi.model.event;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.io.Serializable;
import java.math.BigDecimal;
import java.time.LocalDateTime;

/**
 * 采购金余额变动事件
 * @ext 仅渠道客户采购金账户变动(PURSE_PURCHASE_BALANCE); delta 带符号, 下游累加还原当前余额
 */
@Data
@AllArgsConstructor
@NoArgsConstructor
public class BiPurchaseBalanceChangeEvent implements Serializable {

    /** 余额归属账户(渠道商账号) */
    private Long accountId;

    /** 余额变动额(元), 带符号: 入账为正, 出账为负 */
    private BigDecimal delta;

    /** 业务真实发生时间(余额变动时刻, 由生产方携带) */
    private LocalDateTime occurredAt;
}