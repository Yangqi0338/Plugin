package com.newzkl.platform.plugin.bi.application.service.impl;

import cn.hutool.core.date.DateField;
import cn.hutool.core.date.DateTime;
import cn.hutool.core.date.DateUtil;
import cn.hutool.core.util.StrUtil;
import com.newzkl.platform.base.common.core.redis.RedisEnum;
import com.newzkl.platform.base.common.ddd.model.auth.SecurityUtils;
import com.newzkl.platform.plugin.bi.action.config.BiProperties;
import com.newzkl.platform.plugin.bi.application.service.SupplierService;
import com.newzkl.platform.plugin.bi.application.support.BiCache;
import com.newzkl.platform.plugin.bi.domain.service.SupplierStatDomain;
import com.newzkl.platform.plugin.bi.model.query.SupplierGoodsSalesQuery;
import com.newzkl.platform.plugin.bi.model.query.SupplierHomeQuery;
import com.newzkl.platform.plugin.bi.model.req.supplier.SupplierGoodsSalesRankReq;
import com.newzkl.platform.plugin.bi.model.req.supplier.SupplierSettleTrendReq;
import com.newzkl.platform.plugin.bi.model.res.supplier.GoodsSalesRankItemRes;
import com.newzkl.platform.plugin.bi.model.res.supplier.HomeOverviewRes;
import com.newzkl.platform.plugin.bi.model.res.supplier.SettleTrendItemRes;
import com.newzkl.platform.plugin.bi.model.res.supplier.TodoOverviewRes;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import java.util.List;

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

    // ==================== 供应商 HOME ====================

    @Override
    public HomeOverviewRes supplierHome() {
        Long accountId = SecurityUtils.getAccountId();
        return BiCache.getOrSet(RedisEnum.Key.BI_SUPPLIER_OVERVIEW.getCode(accountId), BiProperties.supplierCacheTtl, () -> {
            SupplierHomeQuery query = new SupplierHomeQuery();
            // 数据隔离: 只统计当前登录供应商自己的宽表增量行
            query.setUserId(accountId);
            return supplierStatDomain.home(query);
        });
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

    /** 供应商供货结算趋势(万元), 独立接口 */
    @Override
    public List<SettleTrendItemRes> supplierSettleTrend(SupplierSettleTrendReq req) {
        Long accountId = SecurityUtils.getAccountId();
        SupplierHomeQuery query = new SupplierHomeQuery();
        // 数据隔离: 只统计当前登录供应商自己的结算趋势
        query.setUserId(accountId);
        fillRange(query, req);
        String key = RedisEnum.Key.BI_SUPPLIER_SETTLE_TREND.getCode(accountId, query.getStartTime(), query.getEndTime());
        return BiCache.getOrSet(key, BiProperties.supplierCacheTtl, () -> supplierStatDomain.settleTrend(query));
    }

    // ==================== 供应商商品销售排行 ====================

    /** 供应商商品销售排行(前 10) */
    @Override
    public List<GoodsSalesRankItemRes> supplierGoodsSalesRank(SupplierGoodsSalesRankReq req) {
        Long accountId = SecurityUtils.getAccountId();
        String sortBy = req == null ? null : req.getSortBy();
        String key = RedisEnum.Key.BI_SUPPLIER_GOODS_RANK.getCode(accountId, sortBy);
        return BiCache.getOrSet(key, BiProperties.supplierCacheTtl, () -> {
            SupplierGoodsSalesQuery query = new SupplierGoodsSalesQuery();
            // 数据隔离: 只统计当前登录供应商自己的商品销售
            query.setUserId(accountId);
            // 排序指标透传(空/非法值由 domain 兜底为销售额), 排名条数由 domain 常量控制
            query.setSortBy(sortBy);
            return supplierStatDomain.goodsSalesRank(query);
        });
    }

    // ==================== 私有 ====================

    /**
     * 装配趋势查询区间(闭区间整天): 缺省取"近 12 个自然月"(本月往前 11 个月的月初 ~ 今天)
     *
     * <p>请求传的是 {@code yyyy-MM-dd} 字符串, 解析与缺省都放在应用层 —— domain 只认边界。
     * 起止颠倒时纠正并告警, 避免静默变成"永远查空"</p>
     */
    private void fillRange(SupplierHomeQuery query, SupplierSettleTrendReq req) {
        DateTime startTime = parseDate(req == null ? null : req.getStartTime(), "startTime");
        DateTime endTime = parseDate(req == null ? null : req.getEndTime(), "endTime");
        DateTime now = DateUtil.date();
        if (startTime == null) {
            startTime = DateUtil.beginOfMonth(DateUtil.offset(now, DateField.MONTH, -11));
        }
        if (endTime == null) {
            endTime = now;
        }
        if (startTime.isAfter(endTime)) {
            log.warn("[BI][supplier] 结算趋势区间起止颠倒, 已自动纠正: startTime={}, endTime={}", startTime, endTime);
            DateTime swap = startTime;
            startTime = endTime;
            endTime = swap;
        }
        query.setStartTime(DateUtil.beginOfDay(startTime));
        query.setEndTime(DateUtil.endOfDay(endTime));
    }

    /**
     * 解析 {@code yyyy-MM-dd} 日期
     *
     * @return 解析结果; 空值或不可解析返回 null(由调用方按缺省处理)
     */
    private DateTime parseDate(String text, String field) {
        if (StrUtil.isBlank(text)) {
            return null;
        }
        try {
            return DateUtil.parse(text.trim());
        } catch (Exception e) {
            log.warn("[BI][supplier] 结算趋势区间字段无法解析, 按缺省处理: {}={}", field, text);
            return null;
        }
    }
}
