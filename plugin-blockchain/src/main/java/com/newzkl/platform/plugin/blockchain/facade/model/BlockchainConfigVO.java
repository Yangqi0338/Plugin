package com.newzkl.platform.plugin.blockchain.facade.model;

import com.newzkl.platform.plugin.blockchain.model.enums.EvidenceBizType;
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
     * @ext JSON 字段 spuAudit, 对应枚举 {@link EvidenceBizType#GOODS_AUDIT}; true=上链
     */
    private Boolean spuAudit;

    /**
     * 订单支付凭证上链开关
     * @ext JSON 字段 orderPay, 对应枚举 {@link EvidenceBizType#ORDER_PAY}; true=上链
     */
    private Boolean orderPay;

    /**
     * 物流发货上链开关
     * @ext JSON 字段 logisticsDelivery, 对应枚举 {@link EvidenceBizType#LOGISTICS_DELIVERY}; true=上链
     */
    private Boolean logisticsDelivery;

    /**
     * 上链价格(元/次)
     * @ext 字典口径存分, 0~9999999; 页面展示由前端换算为元
     */
    private Long chainPrice;

    /**
     * 查询上链场景开关
     *
     * <p>{@code EvidenceBizType} 可配置场景 → 本对象布尔字段的唯一关联点: switch 钉死枚举常量,
     * 枚举增删改名时此处编译期报错强制同步; 未收录场景(注册/退货/结算/证书)不受配置管控, 恒 false</p>
     *
     * @param type 存证业务类型 (null 按 false)
     * @return 该场景开关是否打开
     */
    public boolean sceneOn(EvidenceBizType type) {
        if (type == null) {
            return false;
        }
        switch (type) {
            case GOODS_AUDIT:
                return Boolean.TRUE.equals(spuAudit);
            case ORDER_PAY:
                return Boolean.TRUE.equals(orderPay);
            case LOGISTICS_DELIVERY:
                return Boolean.TRUE.equals(logisticsDelivery);
            default:
                return false;
        }
    }

    /**
     * 查询场景对应配置字段名
     *
     * <p>与 {@link #sceneOn(EvidenceBizType)} 同一关联点: 返回值 = 本对象 JSON 字段名,
     * 供供应商配置查询出参 key 使用, 前端按字段名直接对应保存</p>
     *
     * @param type 存证业务类型 (null 返回 null)
     * @return JSON 字段名 (spuAudit/orderPay/logisticsDelivery); 未收录场景返回 null
     */
    public String sceneField(EvidenceBizType type) {
        if (type == null) {
            return null;
        }
        switch (type) {
            case GOODS_AUDIT:
                return "spuAudit";
            case ORDER_PAY:
                return "orderPay";
            case LOGISTICS_DELIVERY:
                return "logisticsDelivery";
            default:
                return null;
        }
    }

    /**
     * 判断场景是否受配置管控
     *
     * <p>与 {@link #sceneOn(EvidenceBizType)} / {@link #sceneField(EvidenceBizType)} 同一关联点:
     * 受控 = 配置 JSON 有对应字段, 未收录场景(注册/退货/结算/证书)不受管控, 上链判定恒放行</p>
     *
     * @param type 存证业务类型 (null 按不受管控)
     * @return true=受配置管控
     */
    public boolean controlled(EvidenceBizType type) {
        return sceneField(type) != null;
    }
}
