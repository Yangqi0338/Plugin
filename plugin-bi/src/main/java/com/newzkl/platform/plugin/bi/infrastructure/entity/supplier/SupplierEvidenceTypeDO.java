package com.newzkl.platform.plugin.bi.infrastructure.entity.supplier;

import com.newzkl.platform.base.common.ddd.model.enums.account.AccountEnum;
import com.newzkl.platform.plugin.bi.model.annotation.BITableName;
import lombok.Data;
import lombok.EqualsAndHashCode;

/**
 * 供应商存证类型统计宽表
 *
 * <p>按供应商账号隔离, 承载类型分布与趋势计数。
 * 实时表: dws_realtime_supplier_supplier_evidence_type
 * 日表:   dws_day_supplier_supplier_evidence_type</p>
 */
@EqualsAndHashCode(callSuper = true)
@Data
@BITableName(client = AccountEnum.Client.SUPPLIER)
public class SupplierEvidenceTypeDO extends SupplierEvidenceTypeFieldsDO {
}
