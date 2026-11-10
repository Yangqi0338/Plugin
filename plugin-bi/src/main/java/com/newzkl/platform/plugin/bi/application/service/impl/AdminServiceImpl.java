package com.newzkl.platform.plugin.bi.application.service.impl;

import cn.hutool.core.date.DateField;
import cn.hutool.core.date.DateTime;
import cn.hutool.core.date.DateUtil;
import com.newzkl.platform.base.common.core.redis.RedisEnum;
import com.newzkl.platform.base.common.core.redis.utils.RedisUtil;
import com.newzkl.platform.plugin.bi.action.config.BiProperties;
import com.newzkl.platform.plugin.bi.application.service.AdminService;
import com.newzkl.platform.plugin.bi.application.support.BiCache;
import com.newzkl.platform.plugin.bi.domain.service.AdminStatDomain;
import com.newzkl.platform.plugin.bi.model.query.AdminHomeOverviewQuery;
import com.newzkl.platform.plugin.bi.model.query.AdminHomeTradeQuery;
import com.newzkl.platform.plugin.bi.model.query.AdminMonthSummaryQuery;
import com.newzkl.platform.plugin.bi.model.query.AiOverviewQuery;
import com.newzkl.platform.plugin.bi.model.res.admin.AiOverviewRes;
import com.newzkl.platform.plugin.bi.model.res.admin.AiTodayCallCountRes;
import com.newzkl.platform.plugin.bi.model.res.admin.HomeOverviewRes;
import com.newzkl.platform.plugin.bi.model.res.admin.HomeTrendItemRes;
import com.newzkl.platform.plugin.bi.model.res.admin.MonthSummaryRes;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import java.util.List;

/**
 * BI 应用编排服务
 *
 * <p>组合 Domain 层 + 缓存 + 配置, 平台仅保留首页三接口的编排。</p>
 */
@Slf4j
@Service("BIAdminService")
@RequiredArgsConstructor
public class AdminServiceImpl implements AdminService {

    private final AdminStatDomain adminStatDomain;

    /** 首页·实时概况(带缓存) */
    @Override
    public HomeOverviewRes homeOverview() {
        String cacheKey = RedisEnum.Key.BI_ADMIN_OVERVIEW.getCode();
        HomeOverviewRes cached = RedisUtil.get(cacheKey);
        if (cached != null) {
            return cached;
        }

        DateTime today = DateUtil.beginOfDay(DateUtil.date());
        AdminHomeOverviewQuery adminHomeOverviewQuery = new AdminHomeOverviewQuery();
        adminHomeOverviewQuery.setStartTime(today);

        HomeOverviewRes vo = adminStatDomain.homeOverview(adminHomeOverviewQuery);

        try {
            RedisUtil.set(cacheKey, vo, BiProperties.overviewCacheTtl);
        } catch (Exception e) {
            log.warn("写入 overview 缓存失败", e);
        }
        return vo;
    }

    /** 首页·近7日趋势(近6天 + 今天) */
    @Override
    public List<HomeTrendItemRes> homeTrend() {
        return BiCache.getOrSet(RedisEnum.Key.BI_ADMIN_TREND.getCode(), BiProperties.overviewCacheTtl, () -> {
            DateTime now = DateUtil.date();
            AdminHomeTradeQuery query = new AdminHomeTradeQuery();
            query.setStartTime(DateUtil.beginOfDay(DateUtil.offset(now, DateField.DAY_OF_YEAR, -6)));
            query.setEndTime(now);
            return adminStatDomain.homeTrend(query);
        });
    }

    /** 首页·本月累计 */
    @Override
    public MonthSummaryRes monthSummary() {
        return BiCache.getOrSet(RedisEnum.Key.BI_ADMIN_MONTH_SUMMARY.getCode(), BiProperties.overviewCacheTtl,
                () -> adminStatDomain.monthSummary(new AdminMonthSummaryQuery()));
    }

    /** AI 智能中心·概览(带缓存) */
    @Override
    public AiOverviewRes aiOverview() {
        return BiCache.getOrSet(RedisEnum.Key.BI_ADMIN_AI_OVERVIEW.getCode(), BiProperties.overviewCacheTtl,
                () -> adminStatDomain.aiOverview(new AiOverviewQuery()));
    }

    /** AI 智能中心·今日调用次数(带缓存) */
    @Override
    public AiTodayCallCountRes todayCallCount() {
        return BiCache.getOrSet(RedisEnum.Key.BI_ADMIN_AI_TODAY_CALL_COUNT.getCode(), BiProperties.overviewCacheTtl,
                () -> adminStatDomain.todayCallCount(new AiOverviewQuery()));
    }
}