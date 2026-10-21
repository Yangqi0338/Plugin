package com.newzkl.platform.plugin.bi.infrastructure.entity.admin;

import com.newzkl.platform.base.common.ddd.model.enums.account.AccountEnum;
import com.newzkl.platform.plugin.bi.model.annotation.BITableName;
import lombok.Data;
import lombok.EqualsAndHashCode;

/**
 * AI 智能中心·概览宽表(一个查询对应一个宽表)
 *
 * <p>字段 = 概览查询展示字段, 事件落库时累加。
 * 实时表: dws_realtime_admin_ai_overview(今日, 无 bizDate)
 * 日表:   dws_day_admin_ai_overview(T+1, 含 bizDate, 供累计求和)</p>
 */
@EqualsAndHashCode(callSuper = true)
@Data
@BITableName(client = AccountEnum.Client.ADMIN)
public class AiOverviewDO extends AiOverviewFieldsDO {
}
