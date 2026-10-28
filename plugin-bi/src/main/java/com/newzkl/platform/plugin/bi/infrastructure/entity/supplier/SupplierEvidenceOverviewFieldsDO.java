package com.newzkl.platform.plugin.bi.infrastructure.entity.supplier;

import com.newzkl.platform.plugin.bi.infrastructure.entity.BIBaseDO;
import lombok.Data;
import lombok.EqualsAndHashCode;

/** 供应商存证链总览宽表业务字段 */
@EqualsAndHashCode(callSuper = true)
@Data
public abstract class SupplierEvidenceOverviewFieldsDO extends BIBaseDO {

    /** 上链存证数 */
    protected Integer evidenceCount;

    /** 证书签发数 */
    protected Integer certIssueCount;

    /** 核验查询次数 */
    protected Integer verifyCount;
}
