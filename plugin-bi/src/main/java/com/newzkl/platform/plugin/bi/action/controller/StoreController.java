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
import com.newzkl.platform.plugin.bi.application.service.StoreDisplayConfigService;
import com.newzkl.platform.plugin.bi.application.service.StoreService;
import com.newzkl.platform.plugin.bi.model.dto.StoreBrief;
import com.newzkl.platform.plugin.bi.model.dto.StoreDisplayStoreDTO;
import com.newzkl.platform.plugin.bi.domain.adapt.api.StoreStatPushApi;
import com.newzkl.platform.plugin.bi.domain.service.StoreDisplayDomain;
import com.newzkl.platform.plugin.bi.domain.service.StoreStatDomain;
import com.newzkl.platform.plugin.bi.model.query.DatasetOverviewQuery;
import com.newzkl.platform.plugin.bi.model.query.DatasetRecordPageQuery;
import com.newzkl.platform.plugin.bi.model.query.DatasetStoreQuery;
import com.newzkl.platform.plugin.bi.model.query.DatasetTrendQuery;
import com.newzkl.platform.plugin.bi.model.query.StoreSelectableQuery;
import com.newzkl.platform.plugin.bi.model.req.store.StoreDisplayConfigSaveReq;
import com.newzkl.platform.plugin.bi.model.req.store.StoreDisplayStoreAddReq;
import com.newzkl.platform.plugin.bi.model.req.store.StoreDisplayStoreRemoveReq;
import com.newzkl.platform.plugin.bi.model.req.store.StoreHomeReq;
import com.newzkl.platform.plugin.bi.model.res.channel.DatasetDynamicRes;
import com.newzkl.platform.plugin.bi.model.res.channel.DatasetOverviewRes;
import com.newzkl.platform.plugin.bi.model.res.channel.DatasetRecordRes;
import com.newzkl.platform.plugin.bi.model.res.channel.DatasetSummaryRes;
import com.newzkl.platform.plugin.bi.model.res.channel.DatasetTrendRes;
import com.newzkl.platform.plugin.bi.model.res.store.StoreDataflowRes;
import com.newzkl.platform.plugin.bi.model.res.store.StoreDisplayConfigRes;
import com.newzkl.platform.plugin.bi.model.res.store.StoreHomeOverviewRes;
import com.newzkl.platform.plugin.bi.model.res.store.StoreHomeTrendRes;
import com.newzkl.platform.plugin.bi.model.res.store.StoreOnchainSummaryRes;
import jakarta.validation.Valid;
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
     * 门店数据累加配置应用服务(管理后台配置页)
     */
    private final StoreDisplayConfigService storeDisplayConfigService;

    /**
     * 门店经营数据推送触发出站端口(手动触发调试)
     */
    private final StoreStatPushApi storeStatPushApi;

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

    // ==================== 门店数据累加配置(管理后台, 方法级 ADMIN) ====================

    /**
     * 门店展示配置查询
     *
     * <p>26 项指标策略(展示数据值 = 真实 + 演示, 只读) + 累加节奏</p>
     *
     * @return 配置出参
     */
    @RoleLimit(client = {AccountEnum.Client.ADMIN})
    @PostMapping("/display/config")
    public PlatformResult<StoreDisplayConfigRes> config() {
        return PlatformResult.success(storeDisplayConfigService.config());
    }

    /**
     * 门店展示配置整包保存
     *
     * <p>校验触发间隔秒数≥1、随机累加个数≥1、增长数据值≥0; 展示数据值只读不落库</p>
     *
     * @param req 整包保存请求
     * @return 空
     */
    @RoleLimit(client = {AccountEnum.Client.ADMIN})
    @PostMapping("/display/config/save")
    public PlatformResult<Void> saveConfig(@Valid @RequestBody StoreDisplayConfigSaveReq req) {
        storeDisplayConfigService.saveConfig(req);
        return PlatformResult.success();
    }

    /**
     * 已选门店列表
     *
     * @return 选中门店列表
     */
    @RoleLimit(client = {AccountEnum.Client.ADMIN})
    @PostMapping("/display/store/list")
    public PlatformResult<List<StoreDisplayStoreDTO>> listStores() {
        return PlatformResult.success(storeDisplayConfigService.listSelectedStores());
    }

    /**
     * 添加选中门店
     *
     * <p>重复添加幂等返回成功</p>
     *
     * @param req 添加请求(门店ID + 名称快照)
     * @return 空
     */
    @RoleLimit(client = {AccountEnum.Client.ADMIN})
    @PostMapping("/display/store/add")
    public PlatformResult<Void> addStore(@Valid @RequestBody StoreDisplayStoreAddReq req) {
        storeDisplayConfigService.addStore(req);
        return PlatformResult.success();
    }

    /**
     * 移除选中门店
     *
     * @param req 移除请求(门店ID)
     * @return 空
     */
    @RoleLimit(client = {AccountEnum.Client.ADMIN})
    @PostMapping("/display/store/remove")
    public PlatformResult<Void> removeStore(@Valid @RequestBody StoreDisplayStoreRemoveReq req) {
        storeDisplayConfigService.removeStore(req);
        return PlatformResult.success();
    }

    /**
     * 可选门店分页
     *
     * <p>管理端门店分页, 排除已选门店</p>
     *
     * @param query 分页查询(名称关键字/页码/页大小)
     * @return 门店分页
     */
    @RoleLimit(client = {AccountEnum.Client.ADMIN})
    @PostMapping("/display/store/selectable")
    public PlatformResult<Page<StoreDisplayStoreDTO>> selectableStores(
            @RequestBody(required = false) StoreSelectableQuery query) {
        return PlatformResult.success(storeDisplayConfigService.selectableStores(orEmptySelectableQuery(query)));
    }

    /**
     * 可选门店分页入参可空兜底 (前端不传筛选时查全部门店首页)
     *
     * @param query 分页查询, 可为 null
     * @return 非空分页查询
     */
    private StoreSelectableQuery orEmptySelectableQuery(StoreSelectableQuery query) {
        return query == null ? new StoreSelectableQuery() : query;
    }

    /**
     * 手动触发门店经营数据推送 (调试)
     *
     * <p>广播推送触发信号, 各实例对本实例有 SSE 连接的选中门店重聚合(真实+演示)按店推帧;
     * 供验收联调用, 常规推送由累加任务抽中 dataflow 类指标时自动触发</p>
     *
     * @return 空
     */
    @RoleLimit(client = {AccountEnum.Client.ADMIN})
    @PostMapping("/display/push")
    public PlatformResult<Void> push() {
        storeStatPushApi.publishPush();
        return PlatformResult.success();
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
