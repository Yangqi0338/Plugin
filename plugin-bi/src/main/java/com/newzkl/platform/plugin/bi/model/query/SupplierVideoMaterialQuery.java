package com.newzkl.platform.plugin.bi.model.query;

import com.newzkl.platform.base.common.ddd.model.enums.audit.AuditEnum;
import com.newzkl.platform.base.common.ddd.model.enums.content.MaterialEnum;
import com.newzkl.platform.base.common.ddd.model.query.BizPageQuery;
import lombok.Data;

import java.util.List;

/**
 * 供应商视频素材统计分页请求
 */
@Data
public class SupplierVideoMaterialQuery extends BizPageQuery {

    /**
     * 素材业务号
     */
    private String materialNo;

    /**
     * 素材来源
     */
    private MaterialEnum.Source source;

    /**
     * 审核状态列表
     */
    private List<AuditEnum.State> auditStateList;
}
