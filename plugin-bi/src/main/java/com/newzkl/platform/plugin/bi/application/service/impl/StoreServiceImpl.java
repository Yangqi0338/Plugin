package com.newzkl.platform.plugin.bi.application.service.impl;

import cn.hutool.core.collection.CollUtil;
import com.newzkl.platform.base.common.core.redis.RedisEnum;
import com.newzkl.platform.base.common.ddd.model.auth.SecurityUtils;
import com.newzkl.platform.plugin.bi.action.config.BiProperties;
import com.newzkl.platform.plugin.bi.application.service.StoreService;
import com.newzkl.platform.plugin.bi.application.support.BiCache;
import com.newzkl.platform.plugin.bi.domain.adapt.api.StoreContextApi;
import com.newzkl.platform.plugin.bi.domain.service.StoreDisplayDomain;
import com.newzkl.platform.plugin.bi.domain.service.StoreStatDomain;
import com.newzkl.platform.plugin.bi.model.dto.StoreBrief;
import com.newzkl.platform.plugin.bi.model.req.store.StoreHomeReq;
import com.newzkl.platform.plugin.bi.model.res.store.StoreDataflowRes;
import com.newzkl.platform.plugin.bi.model.res.store.StoreHomeOverviewRes;
import com.newzkl.platform.plugin.bi.model.res.store.StoreHomeTrendRes;
import com.newzkl.platform.plugin.bi.model.res.store.StoreOnchainSummaryRes;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import java.util.List;

/**
 * 门店端 BI 应用编排实现
 *
 * <p>storeId 解析(fail-closed): 单店默认直取, 多店必传, 传入非名下门店拒绝;
 * 缓存 key 组合账号+门店, 防跨门店串读</p>
 */
@Slf4j
@Service("BIStoreService")
@RequiredArgsConstructor
public class StoreServiceImpl implements StoreService {

    private final StoreStatDomain storeStatDomain;

    /** 门店上下文出站端口(基础层实现): 名下门店解析/平台门店总量 */
    private final StoreContextApi storeContextApi;

    /** 门店展示配置领域服务: 选中门店判定与演示值叠加(缓存只装真实值, 叠加在缓存读取之后) */
    private final StoreDisplayDomain storeDisplayDomain;

    @Override
    public StoreHomeOverviewRes homeOverview(StoreHomeReq req) {
        StoreBrief store = resolveStore(req);
        if (store == null) {
            return new StoreHomeOverviewRes();
        }
        Long accountId = SecurityUtils.getAccountId();
        String key = RedisEnum.Key.BI_STORE_OVERVIEW.getCode(accountId, store.getStoreId());
        StoreHomeOverviewRes res = BiCache.getOrSet(key, BiProperties.overviewCacheTtl,
                () -> storeStatDomain.overview(store.getStoreId()));
        // 选中门店仅本期(current)叠加演示值, 非选中门店纯真实
        if (storeDisplayDomain.isSelectedStore(store.getStoreId())) {
            res = storeDisplayDomain.overlayOverview(res);
        }
        return res;
    }

    @Override
    public StoreHomeTrendRes homeTrend(StoreHomeReq req) {
        StoreBrief store = resolveStore(req);
        if (store == null) {
            return new StoreHomeTrendRes();
        }
        Long accountId = SecurityUtils.getAccountId();
        String key = RedisEnum.Key.BI_STORE_TREND.getCode(accountId, store.getStoreId());
        return BiCache.getOrSet(key, BiProperties.overviewCacheTtl, () -> storeStatDomain.trend(store.getStoreId()));
    }

    /**
     * 门店上链统计 (storeId 口径对齐数据集接口: 传=归属校验后单店, 不传=登录渠道商全部门店汇总)
     */
    @Override
    public StoreOnchainSummaryRes onchainSummary(StoreHomeReq req) {
        Long accountId = SecurityUtils.getAccountId();
        if (accountId == null) {
            log.warn("[BI][store] 缺少登录账号, fail-closed");
            return StoreOnchainSummaryRes.empty();
        }
        Long storeId = req == null ? null : req.getStoreId();
        if (storeId != null && storeContextApi.listByChannel(accountId).stream()
                .noneMatch(store -> storeId.equals(store.getStoreId()))) {
            log.warn("[BI][store] 门店ID不属于当前渠道商, fail-closed: accountId={}, storeId={}", accountId, storeId);
            return StoreOnchainSummaryRes.empty();
        }
        return overlayOnchainIfSelected(accountId, storeId, storeStatDomain.onchainSummary(accountId, storeId));
    }

    /**
     * 门店经营数据流 (12 项指标累计总量, 缓存 key 组合账号+门店防跨门店串读)
     */
    @Override
    public StoreDataflowRes dataflow(StoreHomeReq req) {
        StoreBrief store = resolveStore(req);
        if (store == null) {
            return new StoreDataflowRes();
        }
        Long accountId = SecurityUtils.getAccountId();
        String key = RedisEnum.Key.BI_STORE_DATAFLOW.getCode(accountId, store.getStoreId());
        StoreDataflowRes res = BiCache.getOrSet(key, BiProperties.overviewCacheTtl,
                () -> storeStatDomain.dataflow(accountId, store.getStoreId()));
        // 口径对齐 SSE 首帧(决策 3): 选中门店叠加演示值, 非选中门店纯真实; 缓存只装真实值
        if (storeDisplayDomain.isSelectedStore(store.getStoreId())) {
            res = storeDisplayDomain.overlayDataflow(res);
        }
        return res;
    }

    /**
     * 门店上下文解析(fail-closed), HTTP 查询与 SSE 订阅共用的同一解析权威
     */
    @Override
    public StoreBrief resolveStore(Long accountId, Long storeId) {
        return resolveStoreContext(accountId, storeId);
    }

    // ==================== 私有 ====================

    private StoreBrief resolveStore(StoreHomeReq req) {
        Long accountId = SecurityUtils.getAccountId();
        if (accountId == null) {
            log.warn("[BI][store] 缺少登录账号, fail-closed");
            return null;
        }
        return resolveStoreContext(accountId, req == null ? null : req.getStoreId());
    }

    /**
     * 门店上下文解析(fail-closed)
     *
     * <p>账号缺失由调用方兜底/名下无门店/多店未传 storeId/storeId 非名下门店均返回 null,
     * 上层返回空壳不出数字或拒绝订阅</p>
     *
     * @param accountId 渠道商账号ID
     * @param reqStoreId 门店ID, 可空
     * @return 解析成功的门店概要, 解析失败返回 null
     */
    private StoreBrief resolveStoreContext(Long accountId, Long reqStoreId) {
        List<StoreBrief> stores = storeContextApi.listByChannel(accountId);
        if (CollUtil.isEmpty(stores)) {
            log.warn("[BI][store] 渠道商名下无门店, fail-closed: accountId={}", accountId);
            return null;
        }
        if (reqStoreId == null) {
            if (stores.size() == 1) {
                // 单店默认直取
                return stores.getFirst();
            }
            log.warn("[BI][store] 渠道商名下多店且未传门店ID, fail-closed: accountId={}, storeCount={}",
                    accountId, stores.size());
            return null;
        }
        StoreBrief matched = stores.stream()
                .filter(store -> reqStoreId.equals(store.getStoreId()))
                .findFirst()
                .orElse(null);
        if (matched == null) {
            log.warn("[BI][store] 门店ID不属于当前渠道商, fail-closed: accountId={}, storeId={}",
                    accountId, reqStoreId);
        }
        return matched;
    }

    /**
     * 上链统计按口径叠加演示值
     *
     * <p>交易节点/可信存证与数据流卡片同源叠加(同一份演示配置); 指定门店按选中门店判定,
     * 全量口径(未传门店)按名下门店与选中门店交集非空判定, 与 dataset summary 全量分支同款(裁定 B);
     * 选中判定与 SSE 首帧同源(决策 1/3)</p>
     *
     * @param accountId 渠道商账号ID
     * @param storeId   门店ID, 可空
     * @param real      真实上链统计出参
     * @return 展示出参
     */
    private StoreOnchainSummaryRes overlayOnchainIfSelected(Long accountId, Long storeId, StoreOnchainSummaryRes real) {
        if (real == null) {
            return null;
        }
        boolean overlay = storeId != null
                ? storeDisplayDomain.isSelectedStore(storeId)
                : StoreOverlaySupport.ownedIntersectsSelected(
                        storeContextApi.listByChannel(accountId), storeDisplayDomain.listSelectedStores());
        return overlay ? storeDisplayDomain.overlayOnchain(real) : real;
    }
}
