package com.newzkl.platform.plugin.openapi.platform.model;

import java.util.List;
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

    /** 原始 SPU ID，分页与详情查询使用相同授权规则。 */
    private List<Long> spuIdList;
}
