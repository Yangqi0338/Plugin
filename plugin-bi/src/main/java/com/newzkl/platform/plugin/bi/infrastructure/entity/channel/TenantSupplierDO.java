package com.newzkl.platform.plugin.bi.infrastructure.entity.channel;

import com.newzkl.platform.base.common.ddd.model.enums.account.AccountEnum;
import com.newzkl.platform.plugin.bi.model.annotation.BITableName;
import lombok.Data;
import lombok.EqualsAndHashCode;

/**
 * 租户供应商统计宽表（逻辑）
 *
 * <p>实时表 dws_realtime_channel_tenant_supplier，日表 dws_day_channel_tenant_supplier</p>
 *
 * @author KC
 */
@EqualsAndHashCode(callSuper = true)
@Data
@BITableName(client = AccountEnum.Client.CHANNEL)
public class TenantSupplierDO extends TenantSupplierFieldsDO {
}
