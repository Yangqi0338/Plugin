package com.newzkl.platform.plugin.bi.action.controller;

import com.newzkl.platform.base.common.core.model.res.PlatformResult;
import com.newzkl.platform.plugin.bi.application.service.AdminService;
import com.newzkl.platform.plugin.bi.model.req.goods.GoodsSalesReq;
import com.newzkl.platform.plugin.bi.model.res.admin.HomeOverviewRes;
import com.newzkl.platform.plugin.bi.model.res.admin.HomeTrendItemRes;
import com.newzkl.platform.plugin.bi.model.res.admin.MonthSummaryRes;
import com.newzkl.platform.plugin.bi.model.res.goods.GoodsSalesItemRes;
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

    /**
     * 平台每个商品(SPU)的总销量/金额(全局口径)
     *
     * @param req 排序/粒度/条数请求(可空), sortBy=count 按销量, payAmount 按 C 端付款金额, 缺省按货款金额
     * @return 商品销售项列表
     */
    @PostMapping("/goodsSales")
    public PlatformResult<List<GoodsSalesItemRes>> goodsSales(@RequestBody(required = false) GoodsSalesReq req) {
        return PlatformResult.success(biAppService.goodsSales(req));
    }
}