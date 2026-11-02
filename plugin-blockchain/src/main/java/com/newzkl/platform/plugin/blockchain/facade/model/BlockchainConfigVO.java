package com.newzkl.platform.plugin.blockchain.facade.model;

import com.newzkl.platform.base.common.ddd.model.enums.blockchain.BlockchainEnum.BizType;
import lombok.Data;

/**
 * 区块链配置视图对象
 */
@Data
public class BlockchainConfigVO {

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
     * 上链价格(元/次)
     */
    private Long chainPrice;

    /**
     * 查询上链场景开关
     */
    public boolean sceneOn(BizType type) {
        if (type == null) {
            return false;
        }
        return switch (type) {
            case GOODS_AUDIT -> Boolean.TRUE.equals(spuAudit);
            case ORDER_PAY -> Boolean.TRUE.equals(orderPay);
            case LOGISTICS_DELIVERY -> Boolean.TRUE.equals(logisticsDelivery);
            default -> false;
        };
    }

    /**
     * 查询场景对应配置字段名 (返回本对象 JSON 字段名, 供应商配置出参 key; 未收录场景返回 null)
     */
    public String sceneField(BizType type) {
        if (type == null) {
            return null;
        }
        return switch (type) {
            case GOODS_AUDIT -> "spuAudit";
            case ORDER_PAY -> "orderPay";
            case LOGISTICS_DELIVERY -> "logisticsDelivery";
            default -> null;
        };
    }

    /**
     * 判断场景是否受配置管控 (受控 = 配置 JSON 有对应字段, 未收录场景恒放行)
     */
    public boolean controlled(BizType type) {
        return sceneField(type) != null;
    }
}
