package com.newzkl.platform.plugin.bi.infrastructure.entity.admin;

import lombok.Data;
import lombok.EqualsAndHashCode;
import com.newzkl.platform.plugin.bi.infrastructure.entity.BIBaseDO;

/** 存证链总览宽表业务字段 */
@EqualsAndHashCode(callSuper = true)
@Data
public abstract class BlockchainOverviewFieldsDO extends BIBaseDO {

    /** 上链存证数 */
    protected Integer evidenceCount;

    /** 证书签发数 */
    protected Integer certIssueCount;

    /** 核验查询次数 */
    protected Integer verifyCount;
}
