package com.newzkl.platform.plugin.bi.infrastructure.entity.admin;

import com.newzkl.platform.base.common.ddd.model.enums.account.AccountEnum;
import com.newzkl.platform.plugin.bi.model.annotation.BITableName;
import lombok.Data;
import lombok.EqualsAndHashCode;

/**
 * 学习内容访问 PV 宽表(逻辑)
 *
 * <p>实时表: dws_realtime_admin_learning_visit_pv(今日)
 * 日表:   dws_day_admin_learning_visit_pv(归档后历史)</p>
 */
@EqualsAndHashCode(callSuper = true)
@Data
@BITableName(client = AccountEnum.Client.ADMIN)
public class LearningVisitPvDO extends LearningVisitPvFieldsDO {
}
