package com.newzkl.platform.plugin.bi.model.res.supplier;

import com.newzkl.platform.base.common.core.model.money.Money;
import lombok.Data;

import java.io.Serializable;

/**
 * 供应商工作台当前值
 */
@Data
public class SupplierWorkbenchCurrentRes implements Serializable {

    /**
     * 在架供货 SKU
     */
    private Integer onShelfSkuCount = 0;

    /**
     * 待审核 SKU
     */
    private Integer pendingAuditSkuCount = 0;

    /**
     * 已分发市场
     */
    private Integer distributedMarketCount = 0;

    /**
     * 覆盖渠道
     */
    private Integer coveredChannelCount = 0;

    /**
     * 保证金余额
     *
     * @ext 单位分
     */
    private Money depositAmount = Money.ZERO;

    /**
     * 商品席位已用
     */
    private Integer seatUsed = 0;

    /**
     * 商品席位总数
     */
    private Integer seatTotal = 0;
}
