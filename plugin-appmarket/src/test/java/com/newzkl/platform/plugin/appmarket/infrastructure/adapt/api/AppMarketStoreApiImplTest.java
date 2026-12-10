package com.newzkl.platform.plugin.appmarket.infrastructure.adapt.api;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.newzkl.platform.base.biz.store.domain.store.service.StoreDomain;
import com.newzkl.platform.base.biz.store.model.dto.StoreDTO;
import com.newzkl.platform.base.biz.store.model.query.StoreQuery;
import com.newzkl.platform.base.biz.store.model.req.StoreReq;
import com.newzkl.platform.base.biz.store.model.res.StoreRes;
import com.newzkl.platform.plugin.appmarket.model.query.AppMarketStorePageQuery;
import com.newzkl.platform.plugin.appmarket.model.res.AppMarketStoreRes;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.mockito.junit.jupiter.MockitoSettings;
import org.mockito.quality.Strictness;

import java.util.List;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

/**
 * 门店出站端口实现测试
 *
 * <p>锁定: 门店查询直连门店域并透传筛选分页; 门店存在性按 ID 集合返回;
 * 开店沿用门店域默认名称与默认LOGO口径; 空入参短路</p>
 *
 * @author noah
 */
@ExtendWith(MockitoExtension.class)
@MockitoSettings(strictness = Strictness.LENIENT)
@DisplayName("门店出站端口实现")
class AppMarketStoreApiImplTest {

    @Mock
    private StoreDomain storeDomain;

    @InjectMocks
    private AppMarketStoreApiImpl appMarketStoreApi;

    @Test
    @DisplayName("门店分页: 透传名称与分页并转出参")
    void pageStores_delegates() {
        StoreRes row = new StoreRes();
        row.setId(3L);
        row.setName("门店A");
        row.setChannelId(10L);
        row.setLogo("https://x/logo.png");
        Page<StoreRes> page = new Page<>();
        page.setRecords(List.of(row));
        when(storeDomain.storePage(any(StoreQuery.class))).thenReturn(page);

        AppMarketStorePageQuery query = new AppMarketStorePageQuery();
        query.setName("门店");
        query.setPageNo(1);
        query.setPageSize(10);
        Page<AppMarketStoreRes> result = appMarketStoreApi.pageStores(query);

        ArgumentCaptor<StoreQuery> captor = ArgumentCaptor.forClass(StoreQuery.class);
        verify(storeDomain).storePage(captor.capture());
        assertEquals("门店", captor.getValue().getName());
        assertEquals(1, captor.getValue().getPageNo());
        assertEquals(10, captor.getValue().getPageSize());
        assertEquals(1, result.getRecords().size());
        AppMarketStoreRes res = result.getRecords().get(0);
        assertEquals(3L, res.getId());
        assertEquals("门店A", res.getName());
        assertEquals(10L, res.getChannelId());
        assertEquals("https://x/logo.png", res.getLogo());
    }

    @Test
    @DisplayName("门店存在性: 逐门店按主键查询, 不走分页富化")
    void existingStoreIds_returnsExistingOnly() {
        when(storeDomain.store(1L)).thenReturn(storeDto(1L));
        when(storeDomain.store(2L)).thenReturn(storeDto(2L));
        when(storeDomain.store(9L)).thenReturn(null);

        Set<Long> existing = appMarketStoreApi.existingStoreIds(List.of(1L, 2L, 9L));

        assertEquals(Set.of(1L, 2L), existing);
        verify(storeDomain, never()).storePage(any(StoreQuery.class));
    }

    @Test
    @DisplayName("门店存在性: 空入参短路不查门店域")
    void existingStoreIds_emptyInput_shortCircuits() {
        assertTrue(appMarketStoreApi.existingStoreIds(List.of()).isEmpty());

        verifyNoInteractions(storeDomain);
    }

    @Test
    @DisplayName("开店: 门店主键与归属账号取渠道商, 名称缺省取默认值, LOGO取默认值")
    void openStore_mapsDefaults() {
        when(storeDomain.storeSave(any(StoreReq.class))).thenReturn(1L, 1L);

        assertTrue(appMarketStoreApi.openStore(10L, "门店A"));
        assertTrue(appMarketStoreApi.openStore(11L, null));

        ArgumentCaptor<StoreReq> captor = ArgumentCaptor.forClass(StoreReq.class);
        verify(storeDomain, org.mockito.Mockito.times(2)).storeSave(captor.capture());
        StoreReq named = captor.getAllValues().get(0);
        assertEquals(10L, named.getId());
        assertEquals(10L, named.getChannelId());
        assertEquals("门店A", named.getName());
        assertEquals("https://zztp.zzxyg88.com/stores/storeLogo.png", named.getLogo());
        StoreReq blank = captor.getAllValues().get(1);
        assertEquals(11L, blank.getId());
        assertEquals("主营门店", blank.getName());
    }

    @Test
    @DisplayName("门店归属: 按门店主键返回归属账号, 门店不存在返回空")
    void storeOwnerId_mapsOwner() {
        StoreDTO store = new StoreDTO();
        store.setId(5L);
        store.setChannelId(10L);
        when(storeDomain.store(5L)).thenReturn(store);
        when(storeDomain.store(6L)).thenReturn(null);

        assertEquals(10L, appMarketStoreApi.storeOwnerId(5L));
        assertNull(appMarketStoreApi.storeOwnerId(6L));
        assertNull(appMarketStoreApi.storeOwnerId(null));
        assertFalse(appMarketStoreApi.storeExists(null));
    }

    private StoreDTO storeDto(Long id) {
        StoreDTO dto = new StoreDTO();
        dto.setId(id);
        return dto;
    }
}
