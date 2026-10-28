package com.newzkl.platform.plugin.bi.infrastructure.entity.admin;

import lombok.Data;
import lombok.EqualsAndHashCode;
import com.newzkl.platform.plugin.bi.infrastructure.entity.BIBaseDO;

/** 存证类型统计宽表业务字段 */
@EqualsAndHashCode(callSuper = true)
@Data
public abstract class EvidenceTypeFieldsDO extends BIBaseDO {

    /** 存证业务类型码(码值与描述待产品确认) */
    protected Integer bizType;

    /** 存证数 */
    protected Integer evidenceCount;
}
