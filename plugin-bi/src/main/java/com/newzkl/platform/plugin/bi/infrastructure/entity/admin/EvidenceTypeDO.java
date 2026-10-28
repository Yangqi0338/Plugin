package com.newzkl.platform.plugin.bi.infrastructure.entity.admin;

import com.newzkl.platform.base.common.ddd.model.enums.account.AccountEnum;
import com.newzkl.platform.plugin.bi.model.annotation.BITableName;
import lombok.Data;
import lombok.EqualsAndHashCode;

/**
 * 存证类型统计宽表(平台端)
 *
 * <p>字段 = 存证类型分布与趋势的计数。
 * 实时表: dws_realtime_admin_evidence_type
 * 日表:   dws_day_admin_evidence_type</p>
 */
@EqualsAndHashCode(callSuper = true)
@Data
@BITableName(client = AccountEnum.Client.ADMIN)
public class EvidenceTypeDO extends EvidenceTypeFieldsDO {
}
