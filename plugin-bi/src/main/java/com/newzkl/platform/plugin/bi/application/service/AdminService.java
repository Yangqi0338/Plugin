package com.newzkl.platform.plugin.bi.application.service;

import com.newzkl.platform.plugin.bi.model.req.learning.LearningVisitTrendReq;
import com.newzkl.platform.plugin.bi.model.res.admin.AiOverviewRes;
import com.newzkl.platform.plugin.bi.model.res.admin.AiTodayCallCountRes;
import com.newzkl.platform.plugin.bi.model.res.admin.HomeOverviewRes;
import com.newzkl.platform.plugin.bi.model.res.admin.HomeTrendItemRes;
import com.newzkl.platform.plugin.bi.model.res.admin.LearningVisitOverviewRes;
import com.newzkl.platform.plugin.bi.model.res.admin.LearningVisitTrendItemRes;
import com.newzkl.platform.plugin.bi.model.res.admin.MonthSummaryRes;

import java.util.List;

/**
 * 平台 BI 应用编排服务
 *
 * <p>平台仅保留首页三接口的编排入口: 实时概况 / 近7日趋势 / 本月累计。</p>
 */
public interface AdminService {

    /** 今日(实时表) + 昨日(日表) 实时概况 */
    HomeOverviewRes homeOverview();

    /** 近7日 GMV + 上链量趋势 */
    List<HomeTrendItemRes> homeTrend();

    /** 本月累计: GMV/订单数/退款/新增会员/新入驻 */
    MonthSummaryRes monthSummary();

    /** AI 智能中心概览: 智能体数量 + 累计调用次数 + 累计生成内容数量 */
    AiOverviewRes aiOverview();

    /** AI 智能中心今日调用次数 */
    AiTodayCallCountRes todayCallCount();

    /** 学习中心今日访问概况: PV 累加 + UV 按账号去重(带缓存) */
    LearningVisitOverviewRes learningVisitOverview();

    /** 学习内容访问趋势(按天 PV/UV, 缺省近 7 日)(带缓存, 缓存键含区间) */
    List<LearningVisitTrendItemRes> learningVisitTrend(LearningVisitTrendReq req);
}