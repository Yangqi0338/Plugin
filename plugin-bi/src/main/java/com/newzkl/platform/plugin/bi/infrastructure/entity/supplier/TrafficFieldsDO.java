package com.newzkl.platform.plugin.bi.infrastructure.entity.supplier;

import com.newzkl.platform.plugin.bi.infrastructure.entity.BIBaseDO;
import com.newzkl.platform.plugin.bi.model.enums.SupplierGoodsBehaviorType;
import lombok.Data;
import lombok.EqualsAndHashCode;
import org.dromara.autotable.annotation.ColumnType;
import org.dromara.autotable.annotation.mysql.MysqlTypeConstant;

/** 供应商流量宽表业务字段 */
@EqualsAndHashCode(callSuper = true)
@Data
public abstract class TrafficFieldsDO extends BIBaseDO {

    /** 商品 SPU 主键 */
    protected Long spuId;

    /** 商品 SKU 主键 */
    protected Long skuId;

    /** 行为类型 */
    @ColumnType(value = MysqlTypeConstant.VARCHAR, length = 255)
    protected SupplierGoodsBehaviorType behaviorType;

    /** 业务日 yyyy-MM-dd */
    protected String statDate;
}
