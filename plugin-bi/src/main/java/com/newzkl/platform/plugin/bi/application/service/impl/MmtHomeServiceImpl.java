package com.newzkl.platform.plugin.bi.application.service.impl;

import com.newzkl.platform.base.common.ddd.model.auth.SecurityUtils;
import com.newzkl.platform.plugin.bi.action.config.BiProperties;
import com.newzkl.platform.plugin.bi.application.service.MmtHomeService;
import com.newzkl.platform.plugin.bi.application.support.BiCache;
import com.newzkl.platform.plugin.bi.domain.service.MmtHomeMonthTrendDomain;
import com.newzkl.platform.plugin.bi.domain.service.MmtHomeRankDomain;
import com.newzkl.platform.plugin.bi.domain.service.MmtHomeStatDomain;
import com.newzkl.platform.plugin.bi.domain.service.MmtHomeTodoDomain;
import com.newzkl.platform.plugin.bi.model.dto.MmtHomeWindow;
import com.newzkl.platform.plugin.bi.model.enums.MmtHomePeriod;
import com.newzkl.platform.plugin.bi.model.req.admin.MmtHomePeriodReq;
import com.newzkl.platform.plugin.bi.model.res.admin.MmtGoodsRankRes;
import com.newzkl.platform.plugin.bi.model.res.admin.MmtHomeMonthTrendRes;
import com.newzkl.platform.plugin.bi.model.res.admin.MmtHomeOverviewRes;
import com.newzkl.platform.plugin.bi.model.res.admin.MmtHomeTodoRes;
import com.newzkl.platform.plugin.bi.model.res.admin.MmtStoreRankRes;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import java.time.LocalDateTime;
import java.util.List;

/**
 * MMT 小中台首页查询服务实现
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class MmtHomeServiceImpl implements MmtHomeService {

    private static final String CACHE_VERSION = "v1";

    private final MmtHomeStatDomain statDomain;

    private final MmtHomeMonthTrendDomain monthTrendDomain;

    private final MmtHomeRankDomain rankDomain;

    private final MmtHomeTodoDomain todoDomain;

    @Override
    public MmtHomeOverviewRes overview(MmtHomePeriodReq req) {
        MmtHomePeriod period = resolvePeriod(req);
        LocalDateTime now = LocalDateTime.now();
        MmtHomeWindow window = MmtHomeWindow.of(period, now);
        String key = cacheKey("overview", period.name(), window.getCurrentEndDate().toString());
        return BiCache.getOrSet(key, BiProperties.mmtHomeCacheTtl, () -> statDomain.overview(window));
    }

    @Override
    public MmtHomeMonthTrendRes monthTrend() {
        LocalDateTime now = LocalDateTime.now();
        String businessDate = now.toLocalDate().toString();
        String key = cacheKey("month-trend", "MONTH", businessDate);
        return BiCache.getOrSet(key, BiProperties.mmtHomeCacheTtl, () -> monthTrendDomain.monthTrend(now));
    }

    @Override
    public List<MmtGoodsRankRes> goodsTop5(MmtHomePeriodReq req) {
        MmtHomePeriod period = resolvePeriod(req);
        LocalDateTime now = LocalDateTime.now();
        MmtHomeWindow window = MmtHomeWindow.of(period, now);
        String key = cacheKey("goods-top5", period.name(), window.getCurrentEndDate().toString());
        return BiCache.getOrSet(key, BiProperties.mmtHomeCacheTtl, () -> rankDomain.goodsTop5(window));
    }

    @Override
    public List<MmtStoreRankRes> storeTop5(MmtHomePeriodReq req) {
        Long accountId = SecurityUtils.getAccountId();
        MmtHomePeriod period = resolvePeriod(req);
        LocalDateTime now = LocalDateTime.now();
        MmtHomeWindow window = MmtHomeWindow.of(period, now);
        String key = cacheKey("store-top5", period.name(), window.getCurrentEndDate().toString())
                + ":" + accountId;
        return BiCache.getOrSet(key, BiProperties.mmtHomeCacheTtl,
                () -> rankDomain.storeTop5(window, accountId));
    }

    @Override
    public MmtHomeTodoRes todo() {
        LocalDateTime now = LocalDateTime.now();
        String key = "bi:mmt:home:" + CACHE_VERSION + ":todo:" + now.toLocalDate();
        return BiCache.getOrSet(key, BiProperties.todoCacheTtl, () -> todoDomain.todo(now));
    }

    private MmtHomePeriod resolvePeriod(MmtHomePeriodReq req) {
        if (req == null) {
            return MmtHomePeriod.TODAY;
        }
        req.validate();
        return req.resolvePeriod();
    }

    private String cacheKey(String block, String period, String businessDate) {
        return "bi:mmt:home:" + CACHE_VERSION + ":" + block + ":" + period + ":" + businessDate;
    }
}
