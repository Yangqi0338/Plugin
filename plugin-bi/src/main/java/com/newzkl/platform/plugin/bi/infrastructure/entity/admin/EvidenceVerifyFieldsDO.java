package com.newzkl.platform.plugin.bi.infrastructure.entity.admin;

import lombok.Data;
import lombok.EqualsAndHashCode;
import com.newzkl.platform.plugin.bi.infrastructure.entity.BIBaseDO;

/** 核验查询统计宽表业务字段 */
@EqualsAndHashCode(callSuper = true)
@Data
public abstract class EvidenceVerifyFieldsDO extends BIBaseDO {

    /** 核验渠道码(1消费者扫码 2供应商核验 3API接口调用 4监管/审计通道) */
    protected Integer verifyChannel;

    /** 核验结果码(1通过 2异常拦截) */
    protected Integer verifyResult;

    /** 核验次数 */
    protected Integer verifyCount;
}
