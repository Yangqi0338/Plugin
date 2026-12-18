package com.newzkl.platform.plugin.bi.action.controller;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.newzkl.platform.base.common.core.model.exception.BaseErrorCode;
import com.newzkl.platform.base.common.core.model.exception.ThrowsException;
import com.newzkl.platform.base.common.core.model.res.PlatformResult;
import com.newzkl.platform.base.common.ddd.action.auth.RoleLimit;
import com.newzkl.platform.base.common.ddd.model.auth.SecurityUtils;
import com.newzkl.platform.base.common.ddd.model.enums.account.AccountEnum;
import com.newzkl.platform.plugin.bi.action.stream.StoreStatSseRegistry;
import com.newzkl.platform.plugin.bi.application.service.StoreDatasetService;
import com.newzkl.platform.plugin.bi.application.service.StoreService;
import com.newzkl.platform.plugin.bi.model.dto.StoreBrief;
import com.newzkl.platform.plugin.bi.domain.service.StoreDisplayDomain;
import com.newzkl.platform.plugin.bi.domain.service.StoreStatDomain;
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
import org.springframework.http.MediaType;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.servlet.mvc.method.annotation.SseEmitter;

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
     * 门店经营数据 SSE 连接表(按门店分组)
     */
    private final StoreStatSseRegistry storeStatSseRegistry;

    /**
     * 门店端统计领域服务(首帧真实聚合)
     */
    private final StoreStatDomain storeStatDomain;

    /**
     * 门店展示配置领域服务(首帧演示值叠加)
     */
    private final StoreDisplayDomain storeDisplayDomain;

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

    /**
     * 订阅门店经营数据流推送 (SSE)
     *
     * <p>数字门店端「经营数据流」主标块实时订阅: 管理端累加任务抽中 dataflow 类指标后广播触发信号,
     * 各实例对本实例有连接的门店重聚合(真实+演示)按店推全量帧; 连上先推首帧当前快照;
     * 门店归属 fail-closed 校验与 HTTP 路径同源(StoreService#resolveStore), 非名下门店拒绝订阅</p>
     *
     * @param storeId 门店ID, 可空(单店账号默认直取唯一门店, 多店账号必传)
     * @return SSE 连接
     */
    @GetMapping(value = "/stream", produces = MediaType.TEXT_EVENT_STREAM_VALUE)
    public SseEmitter stream(@RequestParam(required = false) Long storeId) {
        Long accountId = SecurityUtils.getAccountId();
        ThrowsException.isNull(accountId, BaseErrorCode.USER_NOT_LOGIN, "请先登录");
        StoreBrief store = biAppService.resolveStore(accountId, storeId);
        ThrowsException.isNull(store, BaseErrorCode.NODATA, "门店不存在或无权限订阅");
        SseEmitter emitter = storeStatSseRegistry.register(store.getStoreId(), accountId);
        // 连接建立先推一帧当前快照(直连领域出站口不经缓存, 保证首帧含最新演示累加); 首帧失败不断连
        // 口径对齐决策 3: 选中门店叠演示值, 非选中门店推纯真实帧
        StoreDataflowRes frame = storeStatDomain.dataflow(accountId, store.getStoreId());
        if (frame != null && storeDisplayDomain.isSelectedStore(store.getStoreId())) {
            frame = storeDisplayDomain.overlayDataflow(frame);
        }
        if (frame != null) {
            storeStatSseRegistry.sendTo(emitter, frame);
        }
        return emitter;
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
