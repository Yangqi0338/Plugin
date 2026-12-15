package com.newzkl.platform.plugin.platform.model.req;

import com.newzkl.platform.base.common.ddd.model.query.PageQuery;
import lombok.Data;
import lombok.EqualsAndHashCode;

/**
 * 平台 SPU 审核分页条件
 *
 * @author KC
 */
@Data
@EqualsAndHashCode(callSuper = true)
public class PlatformSpuAuditPageReq extends PageQuery {

    /**
     * 商品名称
     */
    private String name;

    /**
     * 分类 ID
     */
    private Long categoryId;
}
