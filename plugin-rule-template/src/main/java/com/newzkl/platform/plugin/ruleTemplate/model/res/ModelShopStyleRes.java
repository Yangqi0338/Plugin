package com.newzkl.platform.plugin.ruleTemplate.model.res;

import lombok.Data;

import java.util.List;

/**
 * 样板店样式VO
 */
@Data
public class ModelShopStyleRes {

    /** 主键ID */
    private Long id;

    /**
     * 样板店名称
     */
    private String modelShopName;

    /**
     * 样板店描述
     */
    private String modelDescription;

    /**
     * 样式code
     */
    private String styleCode;

    /**
     * 样式内容
     */
    private String styleContent;

    /**
     * 商品id集合
     */
    private List<Long> goodsIdList;

    /**
     * 是否正在使用
     */
    private boolean inUse = false;

    /**
     * 预览图
     */
    private String previewImage;

}
