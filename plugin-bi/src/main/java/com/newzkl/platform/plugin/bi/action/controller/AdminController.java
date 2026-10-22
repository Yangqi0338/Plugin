package com.newzkl.platform.plugin.bi.action.controller;

import com.newzkl.platform.base.common.core.model.res.PlatformResult;
import com.newzkl.platform.base.common.ddd.action.auth.RoleLimit;
import com.newzkl.platform.base.common.ddd.model.enums.account.AccountEnum;
import com.newzkl.platform.plugin.bi.application.service.AdminService;
import com.newzkl.platform.plugin.bi.model.res.admin.AiOverviewRes;
import com.newzkl.platform.plugin.bi.model.res.admin.AiTodayCallCountRes;
import com.newzkl.platform.plugin.bi.model.res.admin.HomeOverviewRes;
import com.newzkl.platform.plugin.bi.model.res.admin.HomeTrendItemRes;
import com.newzkl.platform.plugin.bi.model.res.admin.MonthSummaryRes;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

/**
 * 平台BI控制器
 */
@RestController("biAdminController")
@RequestMapping("/bi/admin")
@RequiredArgsConstructor
@RoleLimit(client = {AccountEnum.Client.ADMIN})
public class AdminController {

    private final AdminService biAppService;

    // ==================== 首页工作台 ====================

    /**
     * 平台首页实时概况
     *
     * @return 平台首页实时概况数据(含今日/累计等聚合指标)
     */
    @PostMapping("/home/overview")
    public PlatformResult<HomeOverviewRes> overview() {
        return PlatformResult.success(biAppService.homeOverview());
    }

    /**
     * 平台近7日交易趋势(近6天 + 今天)
     *
     * @return 逐日交易趋势项列表(第 1 项非首日, 用于画折线图)
     */
    @PostMapping("/home/trend")
    public PlatformResult<List<HomeTrendItemRes>> trend() {
        return PlatformResult.success(biAppService.homeTrend());
    }

    /**
     * 平台本月累计
     *
     * @return 本月累计概要(指标值随当日累计变化)
     */
    @PostMapping("/home/month-summary")
    public PlatformResult<MonthSummaryRes> monthSummary() {
        return PlatformResult.success(biAppService.monthSummary());
    }

    // ==================== AI 智能中心 ====================

    /**
     * AI 智能中心实时概况
     *
     * @return 智能体数量 + 累计调用次数 + 累计生成内容数量
     */
    @PostMapping("/ai/overview")
    public PlatformResult<AiOverviewRes> aiOverview() {
        return PlatformResult.success(biAppService.aiOverview());
    }

    /**
     * AI 智能中心今日调用次数
     *
     * @return 今日调用次数
     */
    @PostMapping("/ai/today-call-count")
    public PlatformResult<AiTodayCallCountRes> todayCallCount() {
        return PlatformResult.success(biAppService.todayCallCount());
    }
}