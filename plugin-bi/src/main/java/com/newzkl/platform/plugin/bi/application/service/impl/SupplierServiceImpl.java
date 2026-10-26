package com.newzkl.platform.plugin.bi.application.service.impl;

import com.newzkl.platform.base.common.core.model.exception.ThrowsException;
import cn.hutool.core.collection.CollUtil;
import cn.hutool.core.date.DateTime;
import cn.hutool.core.date.DateUtil;
import com.newzkl.platform.base.common.core.model.exception.BaseErrorCode;
import com.newzkl.platform.base.common.core.model.exception.PlatformException;
import com.newzkl.platform.base.common.core.redis.RedisEnum;
import com.newzkl.platform.base.common.ddd.model.auth.SecurityUtils;
import com.newzkl.platform.plugin.bi.action.config.BiProperties;
import com.newzkl.platform.plugin.bi.application.service.SupplierService;
import com.newzkl.platform.plugin.bi.application.support.BiCache;
import com.newzkl.platform.plugin.bi.application.support.SupplierHomeAssembler;
import com.newzkl.platform.plugin.bi.domain.adapt.api.SupplierGoodsApi;
import com.newzkl.platform.plugin.bi.domain.service.SupplierStatDomain;
import com.newzkl.platform.plugin.bi.model.query.SupplierGoodsSalesQuery;
import com.newzkl.platform.plugin.bi.model.query.SupplierHomeQuery;
import com.newzkl.platform.plugin.bi.model.req.supplier.SupplierGoodsSalesRankReq;
import com.newzkl.platform.plugin.bi.model.res.supplier.GoodsSalesRankItemRes;
import com.newzkl.platform.plugin.bi.model.res.supplier.HomeOverviewRes;
import com.newzkl.platform.plugin.bi.model.res.supplier.SettleTrendItemRes;
import com.newzkl.platform.plugin.bi.model.res.supplier.TodoOverviewRes;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import java.util.List;
import java.util.Map;
import java.util.Objects;

/**
 * BI 应用编排服务
 *
 * <p>所有 BI 统计查询的编排入口, 组合 Domain 层 + 缓存 + 配置。
 * 按身份端路由: 平台/供应商/渠道商等。</p>
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class SupplierServiceImpl implements SupplierService {
    
    private final SupplierStatDomain supplierStatDomain;

    private final SupplierHomeAssembler supplierHomeAssembler;

    /** 商品名称回查端口(宽表只存 id, 名称按当前值回查) */
    private final SupplierGoodsApi supplierGoodsApi;

    // ==================== 供应商 HOME ====================

    @Override
    public HomeOverviewRes supplierHome() {
        Long accountId = SecurityUtils.getAccountId();
        ThrowsException.isNull(accountId, BaseErrorCode.PARAM, "供应商账号不能为空");
        HomeOverviewRes overview = BiCache.getOrSet(RedisEnum.Key.BI_SUPPLIER_OVERVIEW.getCode(accountId),
                BiProperties.supplierCacheTtl, () -> {
            SupplierHomeQuery query = new SupplierHomeQuery();
            // 数据隔离: 只统计当前登录供应商自己的宽表增量行
            query.setUserId(accountId);
            return supplierStatDomain.home(query);
        });
        return supplierHomeAssembler.assemble(accountId, overview);
    }

    // ==================== 供应商待办 ====================

    /** 供应商待办总览(5 项当前存量) */
    @Override
    public TodoOverviewRes supplierTodo() {
        Long accountId = SecurityUtils.getAccountId();
        return BiCache.getOrSet(RedisEnum.Key.BI_SUPPLIER_TODO.getCode(accountId), BiProperties.todoCacheTtl, () -> {
            SupplierHomeQuery query = new SupplierHomeQuery();
            // 数据隔离: 只统计当前登录供应商自己的待办增量行
            query.setUserId(accountId);
            return supplierStatDomain.todo(query);
        });
    }

    /** 供应商供货结算趋势, 独立接口; 区间固定近 12 个自然月 */
    @Override
    public List<SettleTrendItemRes> supplierSettleTrend() {
        Long accountId = SecurityUtils.getAccountId();
        SupplierHomeQuery query = new SupplierHomeQuery();
        // 数据隔离: 只统计当前登录供应商自己的结算趋势
        query.setUserId(accountId);
        fillRange(query);
        String key = RedisEnum.Key.BI_SUPPLIER_SETTLE_TREND.getCode(accountId);
        return BiCache.getOrSet(key, BiProperties.supplierCacheTtl, () -> supplierStatDomain.settleTrend(query));
    }

    // ==================== 供应商商品销售 ====================

    /** 供应商商品销售排行(前 10) */
    @Override
    public List<GoodsSalesRankItemRes> supplierGoodsSalesRank(SupplierGoodsSalesRankReq req) {
        Long accountId = SecurityUtils.getAccountId();
        String sortBy = req == null ? null : req.getSortBy();
        String key = RedisEnum.Key.BI_SUPPLIER_GOODS_RANK.getCode(accountId, sortBy);
        List<GoodsSalesRankItemRes> ranks = BiCache.getOrSet(key, BiProperties.supplierCacheTtl, () -> {
            SupplierGoodsSalesQuery query = new SupplierGoodsSalesQuery();
            // 数据隔离: 只统计当前登录供应商自己的商品销售
            query.setUserId(accountId);
            // 排序指标透传(空/非法值由 domain 兜底为销售额), 排名条数由 domain 常量控制
            query.setSortBy(sortBy);
            return supplierStatDomain.goodsSalesRank(query);
        });
        // 名称属商品当前值, 不入聚合缓存: 每次按 id 批量回查回填
        fillRankNames(ranks);
        return ranks;
    }

    // ==================== 私有 ====================

    /**
     * 装配结算趋势区间(闭区间整天): 固定取"近 12 个自然月"(本月往前 11 个月的月初 ~ 今天)
     */
    private void fillRange(SupplierHomeQuery query) {
        DateTime now = DateUtil.date();
        query.setStartTime(DateUtil.beginOfDay(DateUtil.beginOfMonth(DateUtil.offsetMonth(now, -11))));
        query.setEndTime(DateUtil.endOfDay(now));
    }

    /** 按 spuId 批量回查商品名称, 回填排行项 */
    private void fillRankNames(List<GoodsSalesRankItemRes> ranks) {
        if (CollUtil.isEmpty(ranks)) {
            return;
        }
        List<Long> spuIds = ranks.stream().map(GoodsSalesRankItemRes::getSpuId)
                .filter(Objects::nonNull).distinct().toList();
        if (spuIds.isEmpty()) {
            return;
        }
        Map<Long, String> spuNameMap = supplierGoodsApi.spuNames(spuIds);
        for (GoodsSalesRankItemRes item : ranks) {
            item.setSpuName(spuNameMap.get(item.getSpuId()));
        }
    }
}
