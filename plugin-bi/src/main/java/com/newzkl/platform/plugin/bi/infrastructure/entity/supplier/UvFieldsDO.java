package com.newzkl.platform.plugin.bi.infrastructure.entity.supplier;

import com.newzkl.platform.plugin.bi.infrastructure.entity.BIBaseDO;
import lombok.Data;
import lombok.EqualsAndHashCode;

/** 供应商去重 UV 宽表业务字段 */
@EqualsAndHashCode(callSuper = true)
@Data
public abstract class UvFieldsDO extends BIBaseDO {

    /** 买家账号(不含明文个人信息) */
    protected String objectId;

    /** 归属门店(买家成交/访问所在门店, 同一买家在不同门店各记一行) */
    protected Long storeId;

    /** 业务日 yyyy-MM-dd */
    protected String statDate;
}
