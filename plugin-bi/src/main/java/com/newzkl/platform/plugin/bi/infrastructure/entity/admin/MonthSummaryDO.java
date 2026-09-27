package com.newzkl.platform.plugin.bi.infrastructure.entity.admin;

import com.newzkl.platform.base.common.ddd.model.enums.account.AccountEnum;
import com.newzkl.platform.plugin.bi.model.annotation.BITableName;
import lombok.Data;
import lombok.EqualsAndHashCode;

/**
 * 首页·本月累计宽表(一个查询对应一个宽表)
 *
 * <p>字段 = 本月累计查询展示字段, 事件落库时累加。
 * 实时表: dws_realtime_admin_month_summary(今日, 无 bizDate)
 * 日表:   dws_day_admin_month_summary(T+1, 含 bizDate, 供本月累计)</p>
 */
@EqualsAndHashCode(callSuper = true)
@Data
@BITableName(client = AccountEnum.Client.ADMIN)
public class MonthSummaryDO extends MonthSummaryFieldsDO {
}
