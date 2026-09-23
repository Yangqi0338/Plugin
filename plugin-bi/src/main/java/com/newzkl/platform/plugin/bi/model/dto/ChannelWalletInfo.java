package com.newzkl.platform.plugin.bi.model.dto;

import com.newzkl.platform.base.common.core.model.money.Money;
import lombok.Data;

import java.io.Serializable;

/**
 * 渠道商钱包当前值
 *
 * <p>钱包类当前值指标(采购金余额/商品席位), 由基础层实时提供, 不走宽表</p>
 */
@Data
public class ChannelWalletInfo implements Serializable {

    /** 采购金余额
     * @ext 单位元; 取钱包 PURCHASE 科目当前值
     */
    private Money purchaseBalance;

    /** 商品席位总数(席)
     */
    private Integer seatTotal;
}