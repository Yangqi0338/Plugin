package com.newzkl.platform.plugin.bi.application.service.impl;

import com.newzkl.platform.base.common.core.model.exception.BusinessException;
import com.newzkl.platform.base.common.ddd.model.auth.SecurityUtils;
import com.newzkl.platform.plugin.bi.domain.adapt.api.StoreContextApi;
import com.newzkl.platform.plugin.bi.domain.service.DatasetStatDomain;
import com.newzkl.platform.plugin.bi.domain.service.StoreDisplayDomain;
import com.newzkl.platform.plugin.bi.model.dto.StoreBrief;
import com.newzkl.platform.plugin.bi.model.dto.StoreDisplayStoreDTO;
import com.newzkl.platform.plugin.bi.model.query.DatasetStoreQuery;
import com.newzkl.platform.plugin.bi.model.query.DatasetTrendQuery;
import com.newzkl.platform.plugin.bi.model.res.channel.DatasetSummaryRes;
import com.newzkl.platform.plugin.bi.model.res.channel.DatasetTrendRes;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.MockedStatic;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mockStatic;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

/**
 * {@code StoreDatasetServiceImpl} 数据集概要演示值叠加测试
 *
 * <p>锁定口径(决策 2/3): storeId 命中选中门店 → 叠加; 非选中门店 → 原值;
 * 全量口径(storeId 空) → 渠道商名下门店与选中门店交集非空即叠加同一份;
 * dataset/trend、dataset/detail/*、dataset/dynamic 不叠加</p>
 *
 * @author noah
 */
@ExtendWith(MockitoExtension.class)
@DisplayName("数据集概要演示值叠加")
class StoreDatasetServiceImplTest {

    private static final Long ACCOUNT_ID = 7L;
    private static final Long STORE_A = 66L;
    private static final Long STORE_B = 67L;

    @Mock
    private DatasetStatDomain datasetStatDomain;

    @Mock
    private StoreContextApi storeContextApi;

    @Mock
    private StoreDisplayDomain storeDisplayDomain;

    private StoreDatasetServiceImpl storeDatasetService;

    @BeforeEach
    void setUp() {
        storeDatasetService = new StoreDatasetServiceImpl(datasetStatDomain, storeContextApi, storeDisplayDomain);
    }

    private static StoreBrief brief(Long storeId) {
        return StoreBrief.builder().storeId(storeId).storeName("门店" + storeId).build();
    }

    private static StoreDisplayStoreDTO selectedStore(Long storeId) {
        return StoreDisplayStoreDTO.builder().storeId(storeId).storeName("选中门店" + storeId).build();
    }

    private static DatasetStoreQuery query(Long storeId) {
        DatasetStoreQuery query = new DatasetStoreQuery();
        query.setStoreId(storeId);
        return query;
    }

    @Test
    @DisplayName("storeId 命中选中门店: 概要叠加演示值")
    void shouldOverlaySummaryWhenStoreSelected() {
        when(storeContextApi.listByChannel(ACCOUNT_ID)).thenReturn(List.of(brief(STORE_A)));
        List<DatasetSummaryRes> real = List.of(new DatasetSummaryRes());
        when(datasetStatDomain.summary(ACCOUNT_ID, STORE_A)).thenReturn(real);
        when(storeDisplayDomain.isSelectedStore(STORE_A)).thenReturn(true);
        List<DatasetSummaryRes> overlaid = List.of(new DatasetSummaryRes());
        when(storeDisplayDomain.overlayDatasetSummary(real)).thenReturn(overlaid);

        try (MockedStatic<SecurityUtils> security = mockStatic(SecurityUtils.class)) {
            security.when(SecurityUtils::getAccountId).thenReturn(ACCOUNT_ID);

            List<DatasetSummaryRes> res = storeDatasetService.summary(query(STORE_A));

            assertSame(overlaid, res);
            verify(storeDisplayDomain).overlayDatasetSummary(real);
        }
    }

    @Test
    @DisplayName("storeId 非选中门店: 概要原值返回, 不触发叠加")
    void shouldReturnRealSummaryWhenStoreNotSelected() {
        when(storeContextApi.listByChannel(ACCOUNT_ID)).thenReturn(List.of(brief(STORE_A)));
        List<DatasetSummaryRes> real = List.of(new DatasetSummaryRes());
        when(datasetStatDomain.summary(ACCOUNT_ID, STORE_A)).thenReturn(real);
        when(storeDisplayDomain.isSelectedStore(STORE_A)).thenReturn(false);

        try (MockedStatic<SecurityUtils> security = mockStatic(SecurityUtils.class)) {
            security.when(SecurityUtils::getAccountId).thenReturn(ACCOUNT_ID);

            List<DatasetSummaryRes> res = storeDatasetService.summary(query(STORE_A));

            assertSame(real, res);
            verify(storeDisplayDomain, never()).overlayDatasetSummary(any());
        }
    }

    @Test
    @DisplayName("全量口径(storeId 空)名下含选中门店: 叠加同一份演示值")
    void shouldOverlaySummaryWhenChannelOwnsSelectedStore() {
        when(storeContextApi.listByChannel(ACCOUNT_ID)).thenReturn(List.of(brief(STORE_A), brief(STORE_B)));
        when(storeDisplayDomain.listSelectedStores()).thenReturn(List.of(selectedStore(STORE_B)));
        List<DatasetSummaryRes> real = List.of(new DatasetSummaryRes());
        when(datasetStatDomain.summary(ACCOUNT_ID, null)).thenReturn(real);
        List<DatasetSummaryRes> overlaid = List.of(new DatasetSummaryRes());
        when(storeDisplayDomain.overlayDatasetSummary(real)).thenReturn(overlaid);

        try (MockedStatic<SecurityUtils> security = mockStatic(SecurityUtils.class)) {
            security.when(SecurityUtils::getAccountId).thenReturn(ACCOUNT_ID);

            List<DatasetSummaryRes> res = storeDatasetService.summary(query(null));

            assertSame(overlaid, res);
            verify(storeDisplayDomain).overlayDatasetSummary(real);
        }
    }

    @Test
    @DisplayName("全量口径(storeId 空)名下不含选中门店: 原值返回, 不触发叠加")
    void shouldReturnRealSummaryWhenChannelOwnsNoSelectedStore() {
        when(storeContextApi.listByChannel(ACCOUNT_ID)).thenReturn(List.of(brief(STORE_A)));
        when(storeDisplayDomain.listSelectedStores()).thenReturn(List.of(selectedStore(99L)));
        List<DatasetSummaryRes> real = List.of(new DatasetSummaryRes());
        when(datasetStatDomain.summary(ACCOUNT_ID, null)).thenReturn(real);

        try (MockedStatic<SecurityUtils> security = mockStatic(SecurityUtils.class)) {
            security.when(SecurityUtils::getAccountId).thenReturn(ACCOUNT_ID);

            List<DatasetSummaryRes> res = storeDatasetService.summary(query(null));

            assertSame(real, res);
            verify(storeDisplayDomain, never()).overlayDatasetSummary(any());
        }
    }

    @Test
    @DisplayName("传入非名下门店: fail-closed 拒绝, 叠加判定不越权放行")
    void shouldRejectStoreNotOwned() {
        when(storeContextApi.listByChannel(ACCOUNT_ID)).thenReturn(List.of(brief(STORE_A)));

        try (MockedStatic<SecurityUtils> security = mockStatic(SecurityUtils.class)) {
            security.when(SecurityUtils::getAccountId).thenReturn(ACCOUNT_ID);

            assertThrows(BusinessException.class, () -> storeDatasetService.summary(query(999L)));
            verify(storeDisplayDomain, never()).overlayDatasetSummary(any());
        }
    }

    @Test
    @DisplayName("dataset trend 不叠加: 趋势接口原值返回(签字范围外不演示)")
    void shouldNotOverlayTrend() {
        when(storeContextApi.listByChannel(ACCOUNT_ID)).thenReturn(List.of(brief(STORE_A)));
        List<DatasetTrendRes> real = List.of();
        when(datasetStatDomain.trend(ACCOUNT_ID, 30, STORE_A)).thenReturn(real);

        try (MockedStatic<SecurityUtils> security = mockStatic(SecurityUtils.class)) {
            security.when(SecurityUtils::getAccountId).thenReturn(ACCOUNT_ID);

            DatasetTrendQuery trendQuery = new DatasetTrendQuery();
            trendQuery.setStoreId(STORE_A);
            trendQuery.setDays(30);

            assertSame(real, storeDatasetService.trend(trendQuery));
            verify(storeDisplayDomain, never()).overlayDatasetSummary(any());
        }
    }
}
