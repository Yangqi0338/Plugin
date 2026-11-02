package com.newzkl.platform.plugin.blockchain.facade.model;

import com.newzkl.platform.base.common.ddd.model.enums.blockchain.BlockchainEnum.BizType;
import lombok.Data;

/**
 * 区块链配置视图对象
 *
 * <p>平台后台「系统设置-业务参数-区块链配置」页签用, 整体以 JSON 存 dict 表
 * {@code BLOCKCHAIN_CONFIG}(1011) 一行, 未配置时读侧兜底全关+价 0</p>
 */
@Data
public class BlockchainConfigVO {

    /**
     * 商品审核上链开关
     * @ext JSON 字段 spuAudit, 对应枚举 {@link BizType#GOODS_AUDIT}; true=上链
     */
    private Boolean spuAudit;

    /**
     * 订单支付凭证上链开关
     * @ext JSON 字段 orderPay, 对应枚举 {@link BizType#ORDER_PAY}; true=上链
     */
    private Boolean orderPay;

    /**
     * 物流发货上链开关
     * @ext JSON 字段 logisticsDelivery, 对应枚举 {@link BizType#LOGISTICS_DELIVERY}; true=上链
     */
    private Boolean logisticsDelivery;

    /**
     * 上链价格(元/次)
     * @ext 字典口径存分, 0~9999999; 页面展示由前端换算为元
     */
    private Long chainPrice;

    /**
     * 查询上链场景开关 ({@code BizType} → 布尔字段的唯一关联点, switch 钉死枚举常量;
     * 未收录场景不受配置管控恒 false)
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
