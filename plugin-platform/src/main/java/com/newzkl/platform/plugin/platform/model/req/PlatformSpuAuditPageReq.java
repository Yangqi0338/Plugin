package com.newzkl.platform.plugin.platform.model.req;

import com.newzkl.platform.base.common.core.model.enums.CommonEnum;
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

    /** 初审通过后，1 查已复审，0 或未传查待复审（含历史 NULL）。 */
    private CommonEnum.YesOrNo platformAuditFlag;
}
