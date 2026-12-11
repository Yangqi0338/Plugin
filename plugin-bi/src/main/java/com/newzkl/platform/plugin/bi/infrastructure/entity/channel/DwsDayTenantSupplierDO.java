package com.newzkl.platform.plugin.bi.infrastructure.entity.channel;

import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;
import lombok.EqualsAndHashCode;
import org.dromara.autotable.annotation.ColumnNotNull;
import org.dromara.autotable.annotation.TableIndex;
import org.dromara.autotable.annotation.TableIndexes;

import java.time.LocalDate;

/**
 * 租户供应商统计日宽表
 *
 * @author KC
 */
@EqualsAndHashCode(callSuper = true)
@Data
@TableName("dws_day_channel_tenant_supplier")
@TableIndexes({
        @TableIndex(name = "biz_date", fields = {"bizDate"}),
        @TableIndex(name = "supplier_id", fields = {"supplierId"})
})
public class DwsDayTenantSupplierDO extends TenantSupplierFieldsDO {

    /**
     * 业务日期
     */
    @ColumnNotNull
    protected LocalDate bizDate;
}
