package com.newzkl.platform.plugin.bi.action.controller;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.newzkl.platform.base.common.core.model.res.PlatformResult;
import com.newzkl.platform.base.common.ddd.action.auth.RoleLimit;
import com.newzkl.platform.base.common.ddd.model.enums.account.AccountEnum;
import com.newzkl.platform.plugin.bi.application.service.StoreDisplayConfigService;
import com.newzkl.platform.plugin.bi.domain.adapt.api.StoreStatPushApi;
import com.newzkl.platform.plugin.bi.model.dto.StoreDisplayStoreDTO;
import com.newzkl.platform.plugin.bi.model.query.StoreSelectableQuery;
import com.newzkl.platform.plugin.bi.model.req.store.StoreDisplayConfigSaveReq;
import com.newzkl.platform.plugin.bi.model.req.store.StoreDisplayStoreAddReq;
import com.newzkl.platform.plugin.bi.model.req.store.StoreDisplayStoreRemoveReq;
import com.newzkl.platform.plugin.bi.model.res.store.StoreDisplayConfigRes;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

/**
 * 门店数据累加配置控制器
 *
 * <p>管理后台「门店数据累加配置」页入口: 可选/已选门店增删查 + 指标与节奏配置查询保存;
 * 配置保存后不推送, 仅累加任务抽中 dataflow 类指标时才触发推送</p>
 *
 * @author noah
 */
@RestController("biStoreDisplayController")
@RequestMapping("/bi/store/display")
@RequiredArgsConstructor
@RoleLimit(client = {AccountEnum.Client.ADMIN})
public class StoreDisplayController {

    private final StoreDisplayConfigService storeDisplayConfigService;

    /**
     * 门店经营数据推送触发出站端口(手动触发调试)
     */
    private final StoreStatPushApi storeStatPushApi;

    /**
     * 门店展示配置查询
     *
     * <p>26 项指标策略(展示数据值 = 真实 + 演示, 只读) + 累加节奏</p>
     *
     * @return 配置出参
     */
    @PostMapping("/config")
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
    @PostMapping("/config/save")
    public PlatformResult<Void> saveConfig(@Valid @RequestBody StoreDisplayConfigSaveReq req) {
        storeDisplayConfigService.saveConfig(req);
        return PlatformResult.success();
    }

    /**
     * 已选门店列表
     *
     * @return 选中门店列表
     */
    @PostMapping("/store/list")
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
    @PostMapping("/store/add")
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
    @PostMapping("/store/remove")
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
    @PostMapping("/store/selectable")
    public PlatformResult<Page<StoreDisplayStoreDTO>> selectableStores(
            @RequestBody(required = false) StoreSelectableQuery query) {
        return PlatformResult.success(storeDisplayConfigService.selectableStores(orEmpty(query)));
    }

    /**
     * 可选门店分页入参可空兜底 (前端不传筛选时查全部门店首页)
     *
     * @param query 分页查询, 可为 null
     * @return 非空分页查询
     */
    private StoreSelectableQuery orEmpty(StoreSelectableQuery query) {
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
    @PostMapping("/push")
    public PlatformResult<Void> push() {
        storeStatPushApi.publishPush();
        return PlatformResult.success();
    }
}
