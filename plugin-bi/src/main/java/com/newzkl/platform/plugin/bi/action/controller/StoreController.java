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
 *
 * <p>登录主体复用渠道商端(client=channel), 门店作上下文: 单店默认直取、多店必传并校验归属;
 * 数据资源中心数据集按门店维度查询, storeId 不传为渠道商全部门店汇总</p>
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
     *
     * @param req 门店参数
     * @return 本期与上期经营指标(供环比)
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
     * 门店上链统计 (链上证书 tab 统计卡片: 交易节点/可信存证/核验通过率)
     *
     * <p>数据源 bi_dataset_record (上链成功事件落库, 存量历史不计入); storeId 口径对齐
     * 数据集接口: 传=归属校验后单店, 不传=登录渠道商全部门店汇总</p>
     *
     * @param req 门店参数 (storeId 可空)
     * @return 统计出参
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
     *
     * @param query 筛选 (storeId 可空)
     * @return 6 大数据集累计条数 + 每数据集最新 3 条明细摘要
     */
    @PostMapping("/dataset/summary")
    public PlatformResult<List<DatasetSummaryRes>> datasetSummary(
            @RequestBody(required = false) ChannelDatasetQuery query) {
        return PlatformResult.success(channelDatasetService.summary(orEmptyDatasetQuery(query)));
    }

    /**
     * 数据集趋势
     *
     * @param query 筛选 (datasetType 必传, days 默认 30, storeId 可空)
     * @return 近 N 天逐日新增
     */
    @PostMapping("/dataset/trend")
    public PlatformResult<List<DatasetTrendItemRes>> datasetTrend(@RequestBody ChannelDatasetQuery query) {
        return PlatformResult.success(channelDatasetService.trend(query));
    }

    /**
     * 数据集明细页概览
     *
     * @param query 筛选 (datasetType 必传, storeId 可空)
     * @return 累计数据记录 + 较上月新增
     */
    @PostMapping("/dataset/detail/overview")
    public PlatformResult<DatasetOverviewRes> datasetDetailOverview(@RequestBody ChannelDatasetQuery query) {
        return PlatformResult.success(channelDatasetService.detailOverview(query));
    }

    /**
     * 数据集行级明细分页
     *
     * @param query 筛选 (datasetType 必传, storeId 可空, 分页)
     * @return 行级明细列表 (快照原文随行)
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
