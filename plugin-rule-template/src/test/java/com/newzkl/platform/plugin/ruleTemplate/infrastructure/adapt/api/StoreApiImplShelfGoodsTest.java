package com.newzkl.platform.plugin.ruleTemplate.infrastructure.adapt.api;

import com.newzkl.platform.base.biz.store.facade.StoreGoodsFacade;
import com.newzkl.platform.base.biz.store.facade.model.ChannelGoodsRpcQuery;
import com.newzkl.platform.base.biz.store.facade.model.StoreGoodsIdsRpcQuery;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.mockito.junit.jupiter.MockitoSettings;
import org.mockito.quality.Strictness;
import org.springframework.test.util.ReflectionTestUtils;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

/**
 * 样式发布出站端口测试
 *
 * <p>锁定: 发布按SPU先判重再选品; SPU映射按渠道商+铺货记录ID透传</p>
 *
 * @author KC
 */
@ExtendWith(MockitoExtension.class)
@MockitoSettings(strictness = Strictness.LENIENT)
@DisplayName("样式发布出站端口")
class StoreApiImplShelfGoodsTest {

    /** 渠道商账号ID */
    private static final Long CHANNEL_ID = 2001L;
    /** SPU ID */
    private static final Long SPU_ID = 9001L;

    @Mock
    private StoreGoodsFacade storeGoodsFacade;

    private StoreApiImpl storeApi;

    @BeforeEach
    void setUp() {
        storeApi = new StoreApiImpl();
        ReflectionTestUtils.setField(storeApi, "storeGoodsFacade", storeGoodsFacade);
    }

    @Test
    @DisplayName("发布: 先按SPU判重, 只为缺失商品选品")
    void shouldFilterThenSelectWithSpuIds() {
        when(storeGoodsFacade.filterNotDistributedGoodsIds(any())).thenReturn(List.of(SPU_ID));

        storeApi.shelfGoods(CHANNEL_ID, List.of(SPU_ID, 9002L));

        ArgumentCaptor<ChannelGoodsRpcQuery> filterCaptor = ArgumentCaptor.forClass(ChannelGoodsRpcQuery.class);
        verify(storeGoodsFacade).filterNotDistributedGoodsIds(filterCaptor.capture());
        assertEquals(CHANNEL_ID, filterCaptor.getValue().getChannelId());
        assertEquals(List.of(SPU_ID, 9002L), filterCaptor.getValue().getSpuIdList());

        ArgumentCaptor<ChannelGoodsRpcQuery> selectCaptor = ArgumentCaptor.forClass(ChannelGoodsRpcQuery.class);
        verify(storeGoodsFacade).selectStyleGoods(selectCaptor.capture());
        assertEquals(List.of(SPU_ID), selectCaptor.getValue().getSpuIdList());
    }

    @Test
    @DisplayName("发布: 全部已选品时不再选品")
    void shouldSkipSelectWhenNothingPending() {
        when(storeGoodsFacade.filterNotDistributedGoodsIds(any())).thenReturn(List.of());

        storeApi.shelfGoods(CHANNEL_ID, List.of(SPU_ID));

        verify(storeGoodsFacade, never()).selectStyleGoods(any());
    }

    @Test
    @DisplayName("发布: 空SPU集合直接跳过")
    void shouldSkipWhenSpuListEmpty() {
        storeApi.shelfGoods(CHANNEL_ID, List.of());

        verifyNoInteractions(storeGoodsFacade);
    }

    @Test
    @DisplayName("SPU映射: 按渠道商+铺货记录ID透传")
    void shouldDelegateSpuIdResolution() {
        when(storeGoodsFacade.querySpuIdsByGoodsIds(any())).thenReturn(List.of(SPU_ID));

        List<Long> spuIds = storeApi.spuIdsByGoodsIds(CHANNEL_ID, List.of(11L, 12L));

        assertEquals(List.of(SPU_ID), spuIds);
        ArgumentCaptor<StoreGoodsIdsRpcQuery> captor = ArgumentCaptor.forClass(StoreGoodsIdsRpcQuery.class);
        verify(storeGoodsFacade).querySpuIdsByGoodsIds(captor.capture());
        assertEquals(CHANNEL_ID, captor.getValue().getChannelId());
        assertEquals(List.of(11L, 12L), captor.getValue().getIdList());
    }
}
