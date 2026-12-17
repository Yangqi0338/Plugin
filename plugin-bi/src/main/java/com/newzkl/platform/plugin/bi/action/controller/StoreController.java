package com.newzkl.platform.plugin.bi.action.controller;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.newzkl.platform.base.common.core.model.res.PlatformResult;
import com.newzkl.platform.base.common.ddd.action.auth.RoleLimit;
import com.newzkl.platform.base.common.ddd.model.enums.account.AccountEnum;
import com.newzkl.platform.plugin.bi.application.service.ChannelDatasetService;
import com.newzkl.platform.plugin.bi.application.service.StoreService;
import com.newzkl.platform.plugin.bi.model.query.ChannelDatasetQuery;
import com.newzkl.platform.plugin.bi.model.req.store.StoreHomeReq;
import com.newzkl.platform.plugin.bi.model.res.channel.DatasetOverviewRes;
import com.newzkl.platform.plugin.bi.model.res.channel.DatasetRecordRes;
import com.newzkl.platform.plugin.bi.model.res.channel.DatasetSummaryRes;
import com.newzkl.platform.plugin.bi.model.res.channel.DatasetTrendItemRes;
import com.newzkl.platform.plugin.bi.model.res.store.StoreDataflowRes;
import com.newzkl.platform.plugin.bi.model.res.store.StoreHomeOverviewRes;
import com.newzkl.platform.plugin.bi.model.res.store.StoreHomeTrendRes;
import com.newzkl.platform.plugin.bi.model.res.store.StoreOnchainSummaryRes;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

/**
 * 数字门店端 BI 控制器
 */
@RestController("biStoreController")
@RequestMapping("/bi/store")
@RequiredArgsConstructor
@RoleLimit(client = {AccountEnum.Client.CHANNEL})
public class StoreController {

    private final StoreService biAppService;

    /**
     * 数据资源中心数据集应用服务
     */
    private final ChannelDatasetService channelDatasetService;

    /**
     * 门店经营数据总览
     */
    @PostMapping("/home/overview")
    public PlatformResult<StoreHomeOverviewRes> homeOverview(@RequestBody(required = false) StoreHomeReq req) {
        return PlatformResult.success(biAppService.homeOverview(req));
    }

    /**
     * 门店近 30 天交易趋势
     *
     * @param req 门店参数
     * @return 逐日订单数与支付金额折线
     */
    @PostMapping("/home/trend")
    public PlatformResult<StoreHomeTrendRes> homeTrend(@RequestBody(required = false) StoreHomeReq req) {
        return PlatformResult.success(biAppService.homeTrend(req));
    }

    /**
     * 门店上链统计交易节点/可信存证/核验通过率
     */
    @PostMapping("/onchain/summary")
    public PlatformResult<StoreOnchainSummaryRes> onchainSummary(@RequestBody(required = false) StoreHomeReq req) {
        return PlatformResult.success(biAppService.onchainSummary(req));
    }

    /**
     * 门店经营数据流
     */
    @PostMapping("/dataflow")
    public PlatformResult<StoreDataflowRes> dataflow(@RequestBody(required = false) StoreHomeReq req) {
        return PlatformResult.success(biAppService.dataflow(req));
    }

    // ==================== 数据资源中心数据集 ====================

    /**
     * 数据资源中心概要
     */
    @PostMapping("/dataset/summary")
    public PlatformResult<List<DatasetSummaryRes>> datasetSummary(
            @RequestBody(required = false) ChannelDatasetQuery query) {
        return PlatformResult.success(channelDatasetService.summary(orEmptyDatasetQuery(query)));
    }

    /**
     * 数据集趋势
     *
     */
    @PostMapping("/dataset/trend")
    public PlatformResult<List<DatasetTrendItemRes>> datasetTrend(@RequestBody ChannelDatasetQuery query) {
        return PlatformResult.success(channelDatasetService.trend(query));
    }

    /**
     * 数据集明细页概览
     */
    @PostMapping("/dataset/detail/overview")
    public PlatformResult<DatasetOverviewRes> datasetDetailOverview(@RequestBody ChannelDatasetQuery query) {
        return PlatformResult.success(channelDatasetService.detailOverview(query));
    }

    /**
     * 数据集行级明细分页
     */
    @PostMapping("/dataset/detail/page")
    public PlatformResult<Page<DatasetRecordRes>> datasetDetailPage(@RequestBody ChannelDatasetQuery query) {
        return PlatformResult.success(channelDatasetService.detailPage(query));
    }

    /**
     * dataset summary 入参可空兜底 (前端不传筛选时按渠道商全量口径)
     */
    private ChannelDatasetQuery orEmptyDatasetQuery(ChannelDatasetQuery query) {
        return query == null ? new ChannelDatasetQuery() : query;
    }
}
