package com.newzkl.platform.plugin.bi.infrastructure.entity.supplier;

import com.newzkl.platform.plugin.bi.infrastructure.entity.BIBaseDO;
import com.newzkl.platform.plugin.bi.model.enums.SupplierUvMetricType;
import lombok.Data;
import lombok.EqualsAndHashCode;
import org.dromara.autotable.annotation.ColumnType;
import org.dromara.autotable.annotation.mysql.MysqlTypeConstant;

/** 供应商去重 UV 宽表业务字段 */
@EqualsAndHashCode(callSuper = true)
@Data
public abstract class UvFieldsDO extends BIBaseDO {

    /** 去重口径 */
    @ColumnType(value = MysqlTypeConstant.VARCHAR, length = 255)
    protected SupplierUvMetricType metricType;

    /** 访客标识 / 买家账号(不含明文个人信息) */
    protected String objectId;

    /** 业务日 yyyy-MM-dd */
    protected String statDate;
}
