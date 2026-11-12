package com.newzkl.platform.plugin.blockchain.facade.model;

import lombok.Data;

/**
 * 供应商区块链配置视图对象
 *
 * <p>供应商端「系统设置-平台功能开关」页签用; 开关显隐由平台配置(07 dict)决定,
 * 本对象仅在平台开启的场景上回供应商自身开关</p>
 */
@Data
public class SupplierConfigVO {

    /**
     * 商品审核上链开关
     */
    private Boolean spuAudit;

    /**
     * 订单支付凭证上链开关
     */
    private Boolean orderPay;

    /**
     * 物流发货上链开关
     */
    private Boolean logisticsDelivery;

    /**
     * 物流签收上链开关 (配置缺键视为关)
     */
    private Boolean logisticsSigned;

    /**
     * 订单确认收货上链开关 (配置缺键视为关)
     */
    private Boolean orderReceive;

    /**
     * 结算打款完成上链开关 (配置缺键视为关)
     */
    private Boolean orderSettle;

    /**
     * 上链价格(元/次)
     */
    private Long chainPrice;
}
