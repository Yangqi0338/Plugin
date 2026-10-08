package com.newzkl.platform.plugin.ruleTemplate.model.res;

import com.newzkl.platform.base.common.ddd.model.res.BaseRes;
import lombok.Data;

import java.util.List;

/**
 * 样板店样式出参
 *
 * <p>由 plugin {@code ModelShopStyleRes} 改名迁入(D10), 内容不变</p>
 */
@Data
public class StoreStyleAppRes extends BaseRes {

    /**
     * 样板店名称
     */
    private String modelShopName;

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
