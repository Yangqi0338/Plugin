package com.newzkl.platform.plugin.bi.infrastructure.entity.channel;

import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;
import lombok.EqualsAndHashCode;
import org.dromara.autotable.annotation.TableIndex;
import org.dromara.autotable.annotation.TableIndexes;

/**
 * 租户供应商统计实时宽表
 *
 * @author KC
 */
@EqualsAndHashCode(callSuper = true)
@Data
@TableName("dws_realtime_channel_tenant_supplier")
@TableIndexes({
        @TableIndex(name = "event_time_id", fields = {"eventTime", "id"}),
        @TableIndex(name = "supplier_id", fields = {"supplierId"})
})
public class DwsRealtimeTenantSupplierDO extends TenantSupplierFieldsDO {
}
