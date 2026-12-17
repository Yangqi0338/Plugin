package com.newzkl.platform.plugin.bi.action.controller;

import com.newzkl.platform.base.common.core.model.res.PlatformResult;
import com.newzkl.platform.base.common.ddd.action.auth.RoleLimit;
import com.newzkl.platform.base.common.ddd.model.enums.account.AccountEnum;
import com.newzkl.platform.plugin.bi.application.service.MmtHomeService;
import com.newzkl.platform.plugin.bi.model.req.admin.MmtHomePeriodReq;
import com.newzkl.platform.plugin.bi.model.res.admin.MmtGoodsRankRes;
import com.newzkl.platform.plugin.bi.model.res.admin.MmtHomeMonthTrendRes;
import com.newzkl.platform.plugin.bi.model.res.admin.MmtHomeOverviewRes;
import com.newzkl.platform.plugin.bi.model.res.admin.MmtHomeTodoRes;
import com.newzkl.platform.plugin.bi.model.res.admin.MmtStoreRankRes;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

/**
 * MMT 首页控制器
 */
@RestController("biMmtHomeController")
@RequestMapping("/bi/admin/mmt/home")
@RequiredArgsConstructor
@RoleLimit(client = {AccountEnum.Client.MMT_CHANNEL})
public class MmtHomeController {

    private final MmtHomeService mmtHomeService;

    /**
     * MMT 首页经营数据
     *
     * @param req 统计周期，缺省今日
     * @return 八项经营指标及环比
     */
    @PostMapping("/overview")
    public PlatformResult<MmtHomeOverviewRes> mmtHomeOverview(
            @RequestBody(required = false) MmtHomePeriodReq req) {
        return PlatformResult.success(mmtHomeService.overview(req));
    }

    /**
     * MMT 首页月度渠道商结算金额与销售订单趋势
     *
     * @return 本月及上月同期趋势
     */
    @PostMapping("/month-trend")
    public PlatformResult<MmtHomeMonthTrendRes> mmtHomeMonthTrend() {
        return PlatformResult.success(mmtHomeService.monthTrend());
    }

    /**
     * MMT 首页商品销量 TOP5
     *
     * @param req 统计周期，缺省今日
     * @return 商品排行
     */
    @PostMapping("/goods-top5")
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
    @PostMapping("/store-top5")
    public PlatformResult<List<MmtStoreRankRes>> mmtHomeStoreTop5(
            @RequestBody(required = false) MmtHomePeriodReq req) {
        return PlatformResult.success(mmtHomeService.storeTop5(req));
    }

    /**
     * MMT 首页待办事项
     *
     * @return 六项待办数量
     */
    @PostMapping("/todo")
    public PlatformResult<MmtHomeTodoRes> mmtHomeTodo() {
        return PlatformResult.success(mmtHomeService.todo());
    }
}
