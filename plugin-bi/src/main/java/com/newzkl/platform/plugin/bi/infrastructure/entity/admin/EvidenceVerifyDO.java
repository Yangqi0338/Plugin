package com.newzkl.platform.plugin.bi.infrastructure.entity.admin;

import com.newzkl.platform.base.common.ddd.model.enums.account.AccountEnum;
import com.newzkl.platform.plugin.bi.model.annotation.BITableName;
import lombok.Data;
import lombok.EqualsAndHashCode;

/**
 * 核验查询统计宽表(平台端)
 *
 * <p>字段 = 核验通过率、异常拦截与渠道分布计数。
 * 实时表: dws_realtime_admin_evidence_verify
 * 日表:   dws_day_admin_evidence_verify</p>
 */
@EqualsAndHashCode(callSuper = true)
@Data
@BITableName(client = AccountEnum.Client.ADMIN)
public class EvidenceVerifyDO extends EvidenceVerifyFieldsDO {
}
