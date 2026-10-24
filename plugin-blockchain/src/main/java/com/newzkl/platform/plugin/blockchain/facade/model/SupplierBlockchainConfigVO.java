package com.newzkl.platform.plugin.blockchain.facade.model;

import lombok.Data;

/**
 * 供应商区块链配置视图对象
 *
 * <p>供应商端「系统设置-平台功能开关」页签用; 开关显隐由平台配置(07 dict)决定,
 * 本对象仅在平台开启的场景上回供应商自身开关</p>
 */
@Data
public class SupplierBlockchainConfigVO {

    /**
     * 商品审核上链开关
     * @ext 对应枚举 EvidenceBizType.GOODS_AUDIT; null=平台未开启(前端不显示), 非null=供应商开关值
     */
    private Boolean spuAudit;

    /**
     * 订单支付凭证上链开关
     * @ext 对应枚举 EvidenceBizType.ORDER_PAY; null=平台未开启(前端不显示), 非null=供应商开关值
     */
    private Boolean orderPay;

    /**
     * 物流发货上链开关
     * @ext 对应枚举 EvidenceBizType.LOGISTICS_DELIVERY; null=平台未开启(前端不显示), 非null=供应商开关值
     */
    private Boolean logisticsDelivery;

    /**
     * 上链价格(元/次)
     * @ext 透传平台配置, 字典口径存分, 0~9999999; 页面展示由前端换算为元
     */
    private Long chainPrice;
}
