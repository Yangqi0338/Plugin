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
import com.newzkl.platform.plugin.bi.model.res.store.StoreOnchainSummaryRes;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.MockedStatic;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.List;
import java.util.function.Supplier;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotSame;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mockStatic;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

/**
 * {@code StoreServiceImpl} 门店三块查询演示值叠加测试
 *
 * <p>锁定口径(决策 1/4): 选中门店 dataflow/overview/onchain 输出真实+演示(叠加发生在缓存读取之后,
 * 缓存只装真实值); 非选中门店纯真实, 不触发 overlay 家族</p>
 *
 * @author noah
 */
@ExtendWith(MockitoExtension.class)
@DisplayName("门店三块查询演示值叠加")
class StoreServiceImplOverlayTest {

    private static final Long ACCOUNT_ID = 7L;
    private static final Long STORE_A = 66L;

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
    @DisplayName("选中门店经营数据流: 返回真实+演示, 缓存装载值仍是真实值")
    void shouldOverlayDataflowWhenStoreSelected() {
        when(storeContextApi.listByChannel(ACCOUNT_ID)).thenReturn(List.of(brief(STORE_A)));
        StoreDataflowRes real = new StoreDataflowRes();
        real.setPageExpose(100L);
        when(storeStatDomain.dataflow(ACCOUNT_ID, STORE_A)).thenReturn(real);
        when(storeDisplayDomain.isSelectedStore(STORE_A)).thenReturn(true);
        StoreDataflowRes overlaid = new StoreDataflowRes();
        overlaid.setPageExpose(130L);
        when(storeDisplayDomain.overlayDataflow(real)).thenReturn(overlaid);

        try (MockedStatic<SecurityUtils> security = mockStatic(SecurityUtils.class);
             MockedStatic<BiCache> cache = mockStatic(BiCache.class)) {
            security.when(SecurityUtils::getAccountId).thenReturn(ACCOUNT_ID);
            loadThrough(cache);

            StoreDataflowRes res = storeService.dataflow(new StoreHomeReq());

            assertNotSame(real, res);
            assertEquals(130L, res.getPageExpose());

            // 缓存读取之后才叠加: 缓存入口装载的 supplier 产出真实值
            ArgumentCaptor<Supplier<StoreDataflowRes>> supplierCaptor =
                    ArgumentCaptor.forClass((Class) Supplier.class);
            cache.verify(() -> BiCache.getOrSet(eq("bi:store:dataflow:7:66"),
                    eq(BiProperties.overviewCacheTtl), supplierCaptor.capture()));
            assertSame(real, supplierCaptor.getValue().get());
            verify(storeDisplayDomain).overlayDataflow(real);
        }
    }

    @Test
    @DisplayName("非选中门店经营数据流: 纯真实值, 不触发叠加")
    void shouldReturnRealDataflowWhenStoreNotSelected() {
        when(storeContextApi.listByChannel(ACCOUNT_ID)).thenReturn(List.of(brief(STORE_A)));
        StoreDataflowRes real = new StoreDataflowRes();
        real.setPageExpose(100L);
        when(storeStatDomain.dataflow(ACCOUNT_ID, STORE_A)).thenReturn(real);
        when(storeDisplayDomain.isSelectedStore(STORE_A)).thenReturn(false);

        try (MockedStatic<SecurityUtils> security = mockStatic(SecurityUtils.class);
             MockedStatic<BiCache> cache = mockStatic(BiCache.class)) {
            security.when(SecurityUtils::getAccountId).thenReturn(ACCOUNT_ID);
            loadThrough(cache);

            StoreDataflowRes res = storeService.dataflow(new StoreHomeReq());

            assertSame(real, res);
            verify(storeDisplayDomain, never()).overlayDataflow(any());
        }
    }

    @Test
    @DisplayName("选中门店经营总览: 本期叠加演示值")
    void shouldOverlayOverviewWhenStoreSelected() {
        when(storeContextApi.listByChannel(ACCOUNT_ID)).thenReturn(List.of(brief(STORE_A)));
        StoreHomeOverviewRes real = new StoreHomeOverviewRes();
        when(storeStatDomain.overview(STORE_A)).thenReturn(real);
        when(storeDisplayDomain.isSelectedStore(STORE_A)).thenReturn(true);
        StoreHomeOverviewRes overlaid = new StoreHomeOverviewRes();
        when(storeDisplayDomain.overlayOverview(real)).thenReturn(overlaid);

        try (MockedStatic<SecurityUtils> security = mockStatic(SecurityUtils.class);
             MockedStatic<BiCache> cache = mockStatic(BiCache.class)) {
            security.when(SecurityUtils::getAccountId).thenReturn(ACCOUNT_ID);
            loadThrough(cache);

            StoreHomeOverviewRes res = storeService.homeOverview(new StoreHomeReq());

            assertNotSame(real, res);
            verify(storeDisplayDomain).overlayOverview(real);
        }
    }

    @Test
    @DisplayName("非选中门店经营总览: 原值返回, 不触发叠加")
    void shouldReturnRealOverviewWhenStoreNotSelected() {
        when(storeContextApi.listByChannel(ACCOUNT_ID)).thenReturn(List.of(brief(STORE_A)));
        StoreHomeOverviewRes real = new StoreHomeOverviewRes();
        when(storeStatDomain.overview(STORE_A)).thenReturn(real);
        when(storeDisplayDomain.isSelectedStore(STORE_A)).thenReturn(false);

        try (MockedStatic<SecurityUtils> security = mockStatic(SecurityUtils.class);
             MockedStatic<BiCache> cache = mockStatic(BiCache.class)) {
            security.when(SecurityUtils::getAccountId).thenReturn(ACCOUNT_ID);
            loadThrough(cache);

            StoreHomeOverviewRes res = storeService.homeOverview(new StoreHomeReq());

            assertSame(real, res);
            verify(storeDisplayDomain, never()).overlayOverview(any());
        }
    }

    @Test
    @DisplayName("选中门店上链统计: 交易节点/可信存证两字段叠加")
    void shouldOverlayOnchainWhenStoreSelected() {
        when(storeContextApi.listByChannel(ACCOUNT_ID)).thenReturn(List.of(brief(STORE_A)));
        StoreHomeReq req = new StoreHomeReq();
        req.setStoreId(STORE_A);
        StoreOnchainSummaryRes real = new StoreOnchainSummaryRes();
        when(storeStatDomain.onchainSummary(ACCOUNT_ID, STORE_A)).thenReturn(real);
        when(storeDisplayDomain.isSelectedStore(STORE_A)).thenReturn(true);
        StoreOnchainSummaryRes overlaid = StoreOnchainSummaryRes.empty();
        when(storeDisplayDomain.overlayOnchain(real)).thenReturn(overlaid);

        try (MockedStatic<SecurityUtils> security = mockStatic(SecurityUtils.class)) {
            security.when(SecurityUtils::getAccountId).thenReturn(ACCOUNT_ID);

            StoreOnchainSummaryRes res = storeService.onchainSummary(req);

            assertNotSame(real, res);
            verify(storeDisplayDomain).overlayOnchain(real);
        }
    }

    @Test
    @DisplayName("非选中门店上链统计: 原值返回, 不触发叠加")
    void shouldReturnRealOnchainWhenStoreNotSelected() {
        when(storeContextApi.listByChannel(ACCOUNT_ID)).thenReturn(List.of(brief(STORE_A)));
        StoreHomeReq req = new StoreHomeReq();
        req.setStoreId(STORE_A);
        StoreOnchainSummaryRes real = new StoreOnchainSummaryRes();
        when(storeStatDomain.onchainSummary(ACCOUNT_ID, STORE_A)).thenReturn(real);
        when(storeDisplayDomain.isSelectedStore(STORE_A)).thenReturn(false);

        try (MockedStatic<SecurityUtils> security = mockStatic(SecurityUtils.class)) {
            security.when(SecurityUtils::getAccountId).thenReturn(ACCOUNT_ID);

            StoreOnchainSummaryRes res = storeService.onchainSummary(req);

            assertSame(real, res);
            verify(storeDisplayDomain, never()).overlayOnchain(any());
        }
    }

    @Test
    @DisplayName("上链统计未传门店(渠道商全量汇总): 不叠加")
    void shouldNotOverlayOnchainWhenStoreIdAbsent() {
        StoreHomeReq req = new StoreHomeReq();
        StoreOnchainSummaryRes real = new StoreOnchainSummaryRes();
        when(storeStatDomain.onchainSummary(ACCOUNT_ID, null)).thenReturn(real);

        try (MockedStatic<SecurityUtils> security = mockStatic(SecurityUtils.class)) {
            security.when(SecurityUtils::getAccountId).thenReturn(ACCOUNT_ID);

            StoreOnchainSummaryRes res = storeService.onchainSummary(req);

            assertSame(real, res);
            verify(storeDisplayDomain, never()).overlayOnchain(any());
        }
    }
}
