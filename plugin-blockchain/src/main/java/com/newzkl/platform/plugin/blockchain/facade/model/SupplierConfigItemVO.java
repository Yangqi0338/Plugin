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
     */
    private String key;

    /**
     * 供应商开关
     */
    private Boolean switchOn;

    /**
     * 上链价格(元/次)
     */
    private Long chainPrice;
}
