package com.newzkl.platform.plugin.bi.action.controller;

import com.newzkl.platform.base.common.core.model.res.PlatformResult;
import com.newzkl.platform.base.common.ddd.action.auth.RoleLimit;
import com.newzkl.platform.base.common.ddd.model.enums.account.AccountEnum;
import com.newzkl.platform.plugin.bi.application.service.AdminService;
import com.newzkl.platform.plugin.bi.application.service.BlockchainStatService;
import com.newzkl.platform.plugin.bi.application.service.MmtHomeService;
import com.newzkl.platform.plugin.bi.model.req.admin.MmtHomePeriodReq;
import com.newzkl.platform.plugin.bi.model.req.learning.LearningVisitTrendReq;
import com.newzkl.platform.plugin.bi.model.res.admin.AiOverviewRes;
import com.newzkl.platform.plugin.bi.model.res.admin.AiTodayCallCountRes;
import com.newzkl.platform.plugin.bi.model.res.admin.BlockchainOverviewRes;
import com.newzkl.platform.plugin.bi.model.res.admin.EvidenceDataStatRes;
import com.newzkl.platform.plugin.bi.model.res.admin.HomeOverviewRes;
import com.newzkl.platform.plugin.bi.model.res.admin.HomeTrendItemRes;
import com.newzkl.platform.plugin.bi.model.res.admin.LearningVisitOverviewRes;
import com.newzkl.platform.plugin.bi.model.res.admin.LearningVisitTrendItemRes;
import com.newzkl.platform.plugin.bi.model.res.admin.MmtGoodsRankRes;
import com.newzkl.platform.plugin.bi.model.res.admin.MmtHomeMonthTrendRes;
import com.newzkl.platform.plugin.bi.model.res.admin.MmtHomeOverviewRes;
import com.newzkl.platform.plugin.bi.model.res.admin.MmtStoreRankRes;
import com.newzkl.platform.plugin.bi.model.res.admin.MonthSummaryRes;
import com.newzkl.platform.plugin.bi.model.res.admin.VerifyQueryStatRes;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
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

    private final BlockchainStatService blockchainStatService;

    private final MmtHomeService mmtHomeService;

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

    // ==================== 存证链 ====================

    /**
     * 平台端存证链总览统计
     *
     * @return 累计存证/今日/昨日/已签发证书/累计核验查询
     */
    @PostMapping("/blockchain/overview")
    public PlatformResult<BlockchainOverviewRes> blockchainOverview() {
        return PlatformResult.success(blockchainStatService.overview());
    }

    /**
     * 平台端存证数据统计
     *
     * @return 类型分布(累计) + 近 30 天趋势
     */
    @PostMapping("/blockchain/evidence/statistics")
    public PlatformResult<EvidenceDataStatRes> blockchainEvidenceStatistics() {
        return PlatformResult.success(blockchainStatService.evidenceStatistics());
    }

    /**
     * 平台端核验查询统计
     *
     * @return 今日/昨日核验、通过率、异常拦截、渠道分布
     */
    @PostMapping("/blockchain/verify/statistics")
    public PlatformResult<VerifyQueryStatRes> blockchainVerifyStatistics() {
        return PlatformResult.success(blockchainStatService.verifyStatistics());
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

    // ==================== 学习中心 ====================

    /**
     * 学习中心今日访问概况
     *
     * @return 今日访问次数(PV) + 今日访问人数(UV, 按账号去重; 游客访问不计)
     */
    @PostMapping("/learning/overview")
    public PlatformResult<LearningVisitOverviewRes> learningOverview() {
        return PlatformResult.success(biAppService.learningVisitOverview());
    }

    /**
     * 学习内容访问趋势
     *
     * @param req 查询区间(缺省近 7 日)
     * @return 逐日访问趋势项列表(区间内无数据日期补 0)
     */
    @PostMapping("/learning/trend")
    public PlatformResult<List<LearningVisitTrendItemRes>> learningTrend(
            @RequestBody(required = false) LearningVisitTrendReq req) {
        return PlatformResult.success(biAppService.learningVisitTrend(req));
    }

    // ==================== MMT 小中台首页 ====================

    /**
     * MMT 首页经营数据
     *
     * @param req 统计周期，缺省今日
     * @return 八项经营指标及环比
     */
    @PostMapping("/mmt/home/overview")
    public PlatformResult<MmtHomeOverviewRes> mmtHomeOverview(
            @RequestBody(required = false) MmtHomePeriodReq req) {
        return PlatformResult.success(mmtHomeService.overview(req));
    }

    /**
     * MMT 首页月度渠道商结算金额与销售订单趋势
     *
     * @return 本月及上月同期趋势
     */
    @PostMapping("/mmt/home/month-trend")
    public PlatformResult<MmtHomeMonthTrendRes> mmtHomeMonthTrend() {
        return PlatformResult.success(mmtHomeService.monthTrend());
    }

    /**
     * MMT 首页商品销量 TOP5
     *
     * @param req 统计周期，缺省今日
     * @return 商品排行
     */
    @PostMapping("/mmt/home/goods-top5")
    public PlatformResult<List<MmtGoodsRankRes>> mmtHomeGoodsTop5(
            @RequestBody(required = false) MmtHomePeriodReq req) {
        return PlatformResult.success(mmtHomeService.goodsTop5(req));
    }

    /**
     * MMT 首页店铺营业额 TOP5
     *
     * @param req 统计周期，缺省今日
     * @return 店铺排行
     */
    @PostMapping("/mmt/home/store-top5")
    public PlatformResult<List<MmtStoreRankRes>> mmtHomeStoreTop5(
            @RequestBody(required = false) MmtHomePeriodReq req) {
        return PlatformResult.success(mmtHomeService.storeTop5(req));
    }
}