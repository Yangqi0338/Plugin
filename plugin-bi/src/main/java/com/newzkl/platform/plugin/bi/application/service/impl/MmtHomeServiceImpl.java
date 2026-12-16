package com.newzkl.platform.plugin.bi.application.service.impl;

import com.newzkl.platform.base.common.core.model.exception.BaseErrorCode;
import com.newzkl.platform.base.common.core.model.exception.ThrowsException;
import com.newzkl.platform.base.common.ddd.model.auth.SecurityUtils;
import com.newzkl.platform.base.common.ddd.model.enums.account.AccountEnum;
import com.newzkl.platform.plugin.bi.action.config.BiProperties;
import com.newzkl.platform.plugin.bi.application.service.MmtHomeService;
import com.newzkl.platform.plugin.bi.application.support.BiCache;
import com.newzkl.platform.plugin.bi.domain.adapt.api.MmtHomeScopeApi;
import com.newzkl.platform.plugin.bi.domain.service.MmtHomeMonthTrendDomain;
import com.newzkl.platform.plugin.bi.domain.service.MmtHomeRankDomain;
import com.newzkl.platform.plugin.bi.domain.service.MmtHomeStatDomain;
import com.newzkl.platform.plugin.bi.model.dto.MmtHomeScope;
import com.newzkl.platform.plugin.bi.model.dto.MmtHomeWindow;
import com.newzkl.platform.plugin.bi.model.enums.MmtHomePeriod;
import com.newzkl.platform.plugin.bi.model.req.admin.MmtHomePeriodReq;
import com.newzkl.platform.plugin.bi.model.res.admin.MmtGoodsRankRes;
import com.newzkl.platform.plugin.bi.model.res.admin.MmtHomeMonthTrendRes;
import com.newzkl.platform.plugin.bi.model.res.admin.MmtHomeOverviewRes;
import com.newzkl.platform.plugin.bi.model.res.admin.MmtStoreRankRes;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.core.env.Environment;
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

    private static final String TRUSTED_APPLICATION_NAME = "mmt";

    private static final String CACHE_VERSION = "v1";

    private final Environment environment;

    private final MmtHomeScopeApi scopeApi;

    private final MmtHomeStatDomain statDomain;

    private final MmtHomeMonthTrendDomain monthTrendDomain;

    private final MmtHomeRankDomain rankDomain;

    @Override
    public MmtHomeOverviewRes overview(MmtHomePeriodReq req) {
        requireAccess();
        MmtHomePeriod period = resolvePeriod(req);
        MmtHomeScope scope = requireScope();
        LocalDateTime now = LocalDateTime.now();
        MmtHomeWindow window = MmtHomeWindow.of(period, now);
        String key = cacheKey(scope, "overview", period.name(), window.getCurrentEndDate().toString());
        return BiCache.getOrSet(key, BiProperties.mmtHomeCacheTtl, () -> statDomain.overview(scope, window));
    }

    @Override
    public MmtHomeMonthTrendRes monthTrend() {
        requireAccess();
        MmtHomeScope scope = requireScope();
        LocalDateTime now = LocalDateTime.now();
        String businessDate = now.toLocalDate().toString();
        String key = cacheKey(scope, "month-trend", "MONTH", businessDate);
        return BiCache.getOrSet(key, BiProperties.mmtHomeCacheTtl, () -> monthTrendDomain.monthTrend(scope, now));
    }

    @Override
    public List<MmtGoodsRankRes> goodsTop5(MmtHomePeriodReq req) {
        requireAccess();
        MmtHomePeriod period = resolvePeriod(req);
        MmtHomeScope scope = requireScope();
        LocalDateTime now = LocalDateTime.now();
        MmtHomeWindow window = MmtHomeWindow.of(period, now);
        String key = cacheKey(scope, "goods-top5", period.name(), window.getCurrentEndDate().toString());
        return BiCache.getOrSet(key, BiProperties.mmtHomeCacheTtl, () -> rankDomain.goodsTop5(scope, window));
    }

    @Override
    public List<MmtStoreRankRes> storeTop5(MmtHomePeriodReq req) {
        Long accountId = requireAccess();
        MmtHomePeriod period = resolvePeriod(req);
        MmtHomeScope scope = requireScope();
        LocalDateTime now = LocalDateTime.now();
        MmtHomeWindow window = MmtHomeWindow.of(period, now);
        String key = cacheKey(scope, "store-top5", period.name(), window.getCurrentEndDate().toString())
                + ":" + accountId;
        return BiCache.getOrSet(key, BiProperties.mmtHomeCacheTtl,
                () -> rankDomain.storeTop5(scope, window, accountId));
    }

    private Long requireAccess() {
        String applicationName = environment.getProperty("spring.application.name");
        ThrowsException.isFalse(TRUSTED_APPLICATION_NAME.equals(applicationName), BaseErrorCode.NO_AUTH,
                "仅 MMT 入口可访问");
        Long accountId = SecurityUtils.getAccountId();
        ThrowsException.isNull(accountId, BaseErrorCode.NO_AUTH, "缺少登录管理账号");
        AccountEnum.Client client = SecurityUtils.getClientOrNull();
        ThrowsException.isTrue(client != AccountEnum.Client.ADMIN, BaseErrorCode.NO_AUTH,
                "仅 MMT 管理账号可访问");
        return accountId;
    }

    private MmtHomePeriod resolvePeriod(MmtHomePeriodReq req) {
        if (req == null) {
            return MmtHomePeriod.TODAY;
        }
        req.validate();
        return req.resolvePeriod();
    }

    private MmtHomeScope requireScope() {
        MmtHomeScope scope = scopeApi.currentScope();
        ThrowsException.isNull(scope, BaseErrorCode.NO_AUTH, "无法确定当前小中台范围");
        return scope;
    }

    private String cacheKey(MmtHomeScope scope, String block, String period, String businessDate) {
        return "bi:mmt:home:" + CACHE_VERSION + ":" + scope.signature() + ":" + block + ":" + period
                + ":" + businessDate;
    }
}
