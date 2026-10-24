package com.newzkl.platform.plugin.blockchain.facade.model;

import lombok.Data;

/**
 * 供应商区块链配置项
 *
 * <p>供应商端配置查询出参的行对象; 仅平台开启的场景出现在列表中, 平台关闭的场景直接不返回</p>
 */
@Data
public class SupplierConfigItemVO {

    /**
     * 上链场景
     * @ext 配置 JSON 字段名 (spuAudit/orderPay/logisticsDelivery), 与保存接口入参字段同名, 前端直接对应
     */
    private String key;

    /**
     * 供应商开关
     * @ext true=开启; 平台已开启前提下回供应商自身开关值, 未配置 = false
     */
    private Boolean switchOn;

    /**
     * 上链价格(元/次)
     * @ext 透传平台配置, 字典口径存分, 0~9999999; 页面展示由前端换算为元
     */
    private Long chainPrice;
}
