package com.newzkl.platform.plugin.bi.application.service.impl;

import com.newzkl.platform.base.common.ddd.model.auth.SecurityUtils;
import com.newzkl.platform.plugin.bi.action.config.BiProperties;
import com.newzkl.platform.plugin.bi.application.support.BiCache;
import com.newzkl.platform.plugin.bi.domain.adapt.api.StoreContextApi;
import com.newzkl.platform.plugin.bi.domain.service.StoreDisplayDomain;
import com.newzkl.platform.plugin.bi.domain.service.StoreStatDomain;
import com.newzkl.platform.plugin.bi.model.dto.StoreBrief;
import com.newzkl.platform.plugin.bi.model.req.store.StoreHomeReq;
import com.newzkl.platform.plugin.bi.model.res.store.StoreDataflowRes;
import com.newzkl.platform.plugin.bi.model.res.store.StoreHomeOverviewRes;
import com.newzkl.platform.plugin.bi.model.res.store.StoreHomeTrendRes;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.MockedStatic;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.List;
import java.util.function.Supplier;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mockStatic;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

/**
 * {@code StoreServiceImpl} 门店上下文解析与缓存键测试
 *
 * <p>锁定(方案 A / D4): 登录主体 = 渠道商账号; 单店默认直取, 多店必传 storeId,
 * 传入非名下门店 fail-closed 不出数字; 缓存键组合账号+门店防跨门店串读</p>
 */
@ExtendWith(MockitoExtension.class)
@DisplayName("门店端 BI 应用编排")
class StoreServiceImplTest {

    private static final Long ACCOUNT_ID = 7L;
    private static final Long STORE_A = 66L;
    private static final Long STORE_B = 67L;

    @Mock
    private StoreStatDomain storeStatDomain;

    @Mock
    private StoreContextApi storeContextApi;

    @Mock
    private StoreDisplayDomain storeDisplayDomain;

    private StoreServiceImpl storeService;

    @BeforeEach
    void setUp() {
        storeService = new StoreServiceImpl(storeStatDomain, storeContextApi, storeDisplayDomain);
    }

    private static StoreBrief brief(Long storeId) {
        return StoreBrief.builder().storeId(storeId).storeName("门店" + storeId).build();
    }

    @SuppressWarnings("unchecked")
    private static <T> T loadThrough(MockedStatic<BiCache> cache) {
        cache.when(() -> BiCache.getOrSet(any(), anyLong(), any()))
                .thenAnswer(invocation -> ((Supplier<Object>) invocation.getArgument(2)).get());
        return null;
    }

    @Test
    @DisplayName("单店默认直取: 不传 storeId 解析名下唯一门店并按账号+门店缓存")
    void shouldDefaultToSingleStore() {
        when(storeContextApi.listByChannel(ACCOUNT_ID)).thenReturn(List.of(brief(STORE_A)));
        StoreHomeOverviewRes expected = new StoreHomeOverviewRes();
        when(storeStatDomain.overview(STORE_A)).thenReturn(expected);

        try (MockedStatic<SecurityUtils> security = mockStatic(SecurityUtils.class);
             MockedStatic<BiCache> cache = mockStatic(BiCache.class)) {
            security.when(SecurityUtils::getAccountId).thenReturn(ACCOUNT_ID);
            loadThrough(cache);

            assertSame(expected, storeService.homeOverview(new StoreHomeReq()));

            cache.verify(() -> BiCache.getOrSet(eq("bi:store:overview:7:66"),
                    eq(BiProperties.overviewCacheTtl), any()));
            verify(storeStatDomain).overview(STORE_A);
        }
    }

    @Test
    @DisplayName("多店未传 storeId fail-closed 返回空壳, 不查宽表")
    void shouldFailClosedWhenMultiStoreWithoutStoreId() {
        when(storeContextApi.listByChannel(ACCOUNT_ID)).thenReturn(List.of(brief(STORE_A), brief(STORE_B)));

        try (MockedStatic<SecurityUtils> security = mockStatic(SecurityUtils.class);
             MockedStatic<BiCache> cache = mockStatic(BiCache.class)) {
            security.when(SecurityUtils::getAccountId).thenReturn(ACCOUNT_ID);

            StoreHomeOverviewRes res = storeService.homeOverview(new StoreHomeReq());
            StoreHomeTrendRes trend = storeService.homeTrend(new StoreHomeReq());

            assertEquals(0, res.getCurrent().getPayOrderCount());
            assertTrue(trend.getPoints().isEmpty());
            verifyNoInteractions(storeStatDomain);
        }
    }

    @Test
    @DisplayName("传入非名下门店 fail-closed 返回空壳")
    void shouldFailClosedWhenStoreNotOwned() {
        when(storeContextApi.listByChannel(ACCOUNT_ID)).thenReturn(List.of(brief(STORE_A)));
        StoreHomeReq req = new StoreHomeReq();
        req.setStoreId(999L);

        try (MockedStatic<SecurityUtils> security = mockStatic(SecurityUtils.class);
             MockedStatic<BiCache> cache = mockStatic(BiCache.class)) {
            security.when(SecurityUtils::getAccountId).thenReturn(ACCOUNT_ID);

            StoreHomeOverviewRes res = storeService.homeOverview(req);

            assertEquals(0, res.getCurrent().getPayOrderCount());
            verifyNoInteractions(storeStatDomain);
        }
    }

    @Test
    @DisplayName("多店传名下 storeId 正常出数并按账号+该门店缓存")
    void shouldResolveOwnedStoreWhenMultiStore() {
        when(storeContextApi.listByChannel(ACCOUNT_ID)).thenReturn(List.of(brief(STORE_A), brief(STORE_B)));
        StoreHomeTrendRes expected = new StoreHomeTrendRes();
        when(storeStatDomain.trend(STORE_B)).thenReturn(expected);
        StoreHomeReq req = new StoreHomeReq();
        req.setStoreId(STORE_B);

        try (MockedStatic<SecurityUtils> security = mockStatic(SecurityUtils.class);
             MockedStatic<BiCache> cache = mockStatic(BiCache.class)) {
            security.when(SecurityUtils::getAccountId).thenReturn(ACCOUNT_ID);
            loadThrough(cache);

            assertSame(expected, storeService.homeTrend(req));

            cache.verify(() -> BiCache.getOrSet(eq("bi:store:trend:7:67"),
                    eq(BiProperties.overviewCacheTtl), any()));
            verify(storeStatDomain).trend(STORE_B);
        }
    }

    @Test
    @DisplayName("经营数据流: 单店直取并按账号+门店数据流缓存键缓存")
    void shouldCacheDataflowByAccountAndStore() {
        when(storeContextApi.listByChannel(ACCOUNT_ID)).thenReturn(List.of(brief(STORE_A)));
        StoreDataflowRes expected = new StoreDataflowRes();
        when(storeStatDomain.dataflow(ACCOUNT_ID, STORE_A)).thenReturn(expected);

        try (MockedStatic<SecurityUtils> security = mockStatic(SecurityUtils.class);
             MockedStatic<BiCache> cache = mockStatic(BiCache.class)) {
            security.when(SecurityUtils::getAccountId).thenReturn(ACCOUNT_ID);
            loadThrough(cache);

            assertSame(expected, storeService.dataflow(new StoreHomeReq()));

            cache.verify(() -> BiCache.getOrSet(eq("bi:store:dataflow:7:66"),
                    eq(BiProperties.overviewCacheTtl), any()));
            verify(storeStatDomain).dataflow(ACCOUNT_ID, STORE_A);
        }
    }

    @Test
    @DisplayName("经营数据流: 多店未传 storeId fail-closed 返回空壳, 不查宽表")
    void shouldFailClosedDataflowWhenMultiStoreWithoutStoreId() {
        when(storeContextApi.listByChannel(ACCOUNT_ID)).thenReturn(List.of(brief(STORE_A), brief(STORE_B)));

        try (MockedStatic<SecurityUtils> security = mockStatic(SecurityUtils.class)) {
            security.when(SecurityUtils::getAccountId).thenReturn(ACCOUNT_ID);

            StoreDataflowRes res = storeService.dataflow(new StoreHomeReq());

            assertEquals(0L, res.getPageExpose());
            verifyNoInteractions(storeStatDomain);
        }
    }
}
