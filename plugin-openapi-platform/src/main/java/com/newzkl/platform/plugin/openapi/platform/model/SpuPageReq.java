package com.newzkl.platform.plugin.openapi.platform.model;

import com.newzkl.platform.base.common.ddd.model.query.PageQuery;
import lombok.Data;
import lombok.EqualsAndHashCode;

/**
 * 渠道供应商 SPU 分页条件
 *
 * @author KC
 */
@Data
@EqualsAndHashCode(callSuper = true)
public class SpuPageReq extends PageQuery {

    /**
     * 商品名称关键词
     */
    private String name;

    /**
     * 商品分类 ID
     */
    private Long categoryId;
}
