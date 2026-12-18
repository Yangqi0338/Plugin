package com.newzkl.platform.plugin.bi.action.controller;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.newzkl.platform.base.common.core.model.res.PlatformResult;
import com.newzkl.platform.base.common.ddd.action.auth.RoleLimit;
import com.newzkl.platform.base.common.ddd.model.enums.account.AccountEnum;
import com.newzkl.platform.plugin.bi.application.service.StoreDatasetService;
import com.newzkl.platform.plugin.bi.application.service.StoreService;
import com.newzkl.platform.plugin.bi.model.query.DatasetOverviewQuery;
import com.newzkl.platform.plugin.bi.model.query.DatasetRecordPageQuery;
import com.newzkl.platform.plugin.bi.model.query.DatasetStoreQuery;
import com.newzkl.platform.plugin.bi.model.query.DatasetTrendQuery;
import com.newzkl.platform.plugin.bi.model.req.store.StoreHomeReq;
import com.newzkl.platform.plugin.bi.model.res.channel.DatasetDynamicRes;
import com.newzkl.platform.plugin.bi.model.res.channel.DatasetOverviewRes;
import com.newzkl.platform.plugin.bi.model.res.channel.DatasetRecordRes;
import com.newzkl.platform.plugin.bi.model.res.channel.DatasetSummaryRes;
import com.newzkl.platform.plugin.bi.model.res.channel.DatasetTrendRes;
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
    private final StoreDatasetService storeDatasetService;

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
    public PlatformResult<List<DatasetSummaryRes>> datasetSummary(@RequestBody(required = false) DatasetStoreQuery query) {
        return PlatformResult.success(storeDatasetService.summary(orEmptyDatasetStoreQuery(query)));
    }

    /**
     * 数据集趋势
     *
     */
    @PostMapping("/dataset/trend")
    public PlatformResult<List<DatasetTrendRes>> datasetTrend(@RequestBody DatasetTrendQuery query) {
        return PlatformResult.success(storeDatasetService.trend(query));
    }

    /**
     * 最新数据动态 (最新批次增量最多的前 3 个数据集)
     */
    @PostMapping("/dataset/dynamic")
    public PlatformResult<List<DatasetDynamicRes>> datasetDynamic(@RequestBody(required = false) DatasetStoreQuery query) {
        return PlatformResult.success(storeDatasetService.dynamic(orEmptyDatasetStoreQuery(query)));
    }

    /**
     * 数据集明细页概览
     */
    @PostMapping("/dataset/detail/overview")
    public PlatformResult<DatasetOverviewRes> datasetDetailOverview(@RequestBody DatasetOverviewQuery query) {
        return PlatformResult.success(storeDatasetService.detailOverview(query));
    }

    /**
     * 数据集行级明细分页
     */
    @PostMapping("/dataset/detail/page")
    public PlatformResult<Page<DatasetRecordRes>> datasetDetailPage(@RequestBody DatasetRecordPageQuery query) {
        return PlatformResult.success(storeDatasetService.detailPage(query));
    }

    /**
     * dataset summary/dynamic 入参可空兜底 (前端不传筛选时按渠道商全量口径)
     */
    private DatasetStoreQuery orEmptyDatasetStoreQuery(DatasetStoreQuery query) {
        return query == null ? new DatasetStoreQuery() : query;
    }
}
