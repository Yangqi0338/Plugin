package com.newzkl.platform.plugin.bi.domain.service;

import com.newzkl.platform.plugin.bi.model.query.AdminHomeOverviewQuery;
import com.newzkl.platform.plugin.bi.model.query.AdminHomeTradeQuery;
import com.newzkl.platform.plugin.bi.model.query.AdminMonthSummaryQuery;
import com.newzkl.platform.plugin.bi.model.query.AiOverviewQuery;
import com.newzkl.platform.plugin.bi.model.res.admin.AiOverviewRes;
import com.newzkl.platform.plugin.bi.model.res.admin.AiTodayCallCountRes;
import com.newzkl.platform.plugin.bi.model.res.admin.HomeOverviewRes;
import com.newzkl.platform.plugin.bi.model.res.admin.HomeTrendItemRes;
import com.newzkl.platform.plugin.bi.model.res.admin.MonthSummaryRes;

import java.util.List;

/**
 * 平台侧(admin)统计领域服务
 */
public interface AdminStatDomain {

    /** 今日(实时表) + 昨日(日表) 实时概况 */
    HomeOverviewRes homeOverview(AdminHomeOverviewQuery query);

    /** 近7日 GMV + 上链量趋势(折线图列表): 历史日走日表, 今天走实时表 */
    List<HomeTrendItemRes> homeTrend(AdminHomeTradeQuery query);

    /** 本月累计(实时表 + 本月日表): GMV/订单数/退款/新增会员/新入驻 */
    MonthSummaryRes monthSummary(AdminMonthSummaryQuery query);

    /** AI 智能中心概览: 智能体数量 + 累计调用次数 + 累计生成内容数量(实时表 + 全量日表) */
    AiOverviewRes aiOverview(AiOverviewQuery query);

    /** AI 智能中心今日调用次数(仅实时表) */
    AiTodayCallCountRes todayCallCount(AiOverviewQuery query);
}