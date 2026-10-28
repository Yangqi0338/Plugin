package com.newzkl.platform.plugin.bi.infrastructure.entity.supplier;

import com.newzkl.platform.base.common.ddd.model.enums.account.AccountEnum;
import com.newzkl.platform.plugin.bi.model.annotation.BITableName;
import lombok.Data;
import lombok.EqualsAndHashCode;

/**
 * 供应商存证链总览宽表
 *
 * <p>按供应商账号隔离, 一行只承载当前供应商的增量计数。
 * 实时表: dws_realtime_supplier_supplier_evidence_overview
 * 日表:   dws_day_supplier_supplier_evidence_overview</p>
 */
@EqualsAndHashCode(callSuper = true)
@Data
@BITableName(client = AccountEnum.Client.SUPPLIER)
public class SupplierEvidenceOverviewDO extends SupplierEvidenceOverviewFieldsDO {
}
