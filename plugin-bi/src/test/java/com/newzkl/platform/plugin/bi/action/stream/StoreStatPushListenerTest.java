package com.newzkl.platform.plugin.bi.action.stream;

import com.newzkl.platform.plugin.bi.application.support.BiCache;
import com.newzkl.platform.plugin.bi.domain.service.StoreDisplayDomain;
import com.newzkl.platform.plugin.bi.domain.service.StoreStatDomain;
import com.newzkl.platform.plugin.bi.model.res.store.StoreDataflowRes;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.MockedStatic;
import org.mockito.junit.jupiter.MockitoExtension;
import org.mockito.junit.jupiter.MockitoSettings;
import org.mockito.quality.Strictness;
import org.redisson.api.RedissonClient;

import java.util.Map;
import java.util.Set;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;
import static org.mockito.Mockito.mockStatic;

/**
 * {@link StoreStatPushListener} 纯 Mockito 单测(不起 Spring)
 *
 * <p>覆盖:收到触发信号后有连接门店逐店清缓存重聚合推帧、无连接不聚合不推、未选中门店跳过</p>
 *
 * @author noah
 */
@ExtendWith(MockitoExtension.class)
@MockitoSettings(strictness = Strictness.LENIENT)
@DisplayName("门店经营数据推送触发监听")
class StoreStatPushListenerTest {

    private static final Long STORE_1 = 1L;
    private static final Long STORE_2 = 2L;
    private static final Long ACCOUNT_A = 100L;
    private static final Long ACCOUNT_B = 200L;

    @Mock
    private StoreStatSseRegistry registry;

    @Mock
    private StoreDisplayDomain storeDisplayDomain;

    @Mock
    private StoreStatDomain storeStatDomain;

    private StoreStatPushListener listener;

    @BeforeEach
    void setUp() {
        listener = new StoreStatPushListener(mock(RedissonClient.class), registry, storeDisplayDomain, storeStatDomain);
    }

    @Test
    @DisplayName("收到信号且有连接: 选中门店逐店重聚合, 各店 broadcast 一帧")
    void pushReaggregatesAndBroadcastsPerStore() {
        when(registry.connectedAccountsByStore())
                .thenReturn(Map.of(STORE_1, Set.of(ACCOUNT_A), STORE_2, Set.of(ACCOUNT_B)));
        when(storeDisplayDomain.isSelectedStore(STORE_1)).thenReturn(true);
        when(storeDisplayDomain.isSelectedStore(STORE_2)).thenReturn(true);
        StoreDataflowRes real1 = new StoreDataflowRes();
        StoreDataflowRes real2 = new StoreDataflowRes();
        when(storeStatDomain.dataflow(ACCOUNT_A, STORE_1)).thenReturn(real1);
        when(storeStatDomain.dataflow(ACCOUNT_B, STORE_2)).thenReturn(real2);
        StoreDataflowRes frame1 = new StoreDataflowRes();
        StoreDataflowRes frame2 = new StoreDataflowRes();
        when(storeDisplayDomain.overlayDataflow(real1)).thenReturn(frame1);
        when(storeDisplayDomain.overlayDataflow(real2)).thenReturn(frame2);

        listener.push();

        verify(registry).broadcast(STORE_1, frame1);
        verify(registry).broadcast(STORE_2, frame2);
    }

    @Test
    @DisplayName("逐店清 BI_STORE_DATAFLOW 缓存(账号+门店键)")
    void pushEvictsDataflowCachePerAccountAndStore() {
        when(registry.connectedAccountsByStore())
                .thenReturn(Map.of(STORE_1, Set.of(ACCOUNT_A), STORE_2, Set.of(ACCOUNT_B)));
        when(storeDisplayDomain.isSelectedStore(anyLong())).thenReturn(true);
        when(storeStatDomain.dataflow(anyLong(), anyLong())).thenReturn(new StoreDataflowRes());
        when(storeDisplayDomain.overlayDataflow(any())).thenReturn(new StoreDataflowRes());

        try (MockedStatic<BiCache> cache = mockStatic(BiCache.class)) {
            listener.push();

            cache.verify(() -> BiCache.evict("bi:store:dataflow:" + ACCOUNT_A + ":" + STORE_1));
            cache.verify(() -> BiCache.evict("bi:store:dataflow:" + ACCOUNT_B + ":" + STORE_2));
        }
    }

    @Test
    @DisplayName("无连接: 不清缓存不聚合不推")
    void pushSkipsAllWhenNoConnections() {
        when(registry.connectedAccountsByStore()).thenReturn(Map.of());

        listener.push();

        verifyNoInteractions(storeDisplayDomain, storeStatDomain);
        verify(registry, never()).broadcast(any(), any());
    }

    @Test
    @DisplayName("未选中门店推纯真实帧: 不叠 demo 不清缓存, 选中门店照常叠演示推帧")
    void pushBroadcastsPureRealFrameForUnselectedStore() {
        when(registry.connectedAccountsByStore())
                .thenReturn(Map.of(STORE_1, Set.of(ACCOUNT_A), STORE_2, Set.of(ACCOUNT_B)));
        when(storeDisplayDomain.isSelectedStore(STORE_1)).thenReturn(false);
        when(storeDisplayDomain.isSelectedStore(STORE_2)).thenReturn(true);
        StoreDataflowRes real1 = new StoreDataflowRes();
        real1.setPageExpose(111L);
        StoreDataflowRes real2 = new StoreDataflowRes();
        real2.setPageExpose(222L);
        when(storeStatDomain.dataflow(ACCOUNT_A, STORE_1)).thenReturn(real1);
        when(storeStatDomain.dataflow(ACCOUNT_B, STORE_2)).thenReturn(real2);
        StoreDataflowRes frame2 = new StoreDataflowRes();
        frame2.setPageExpose(333L);
        when(storeDisplayDomain.overlayDataflow(real2)).thenReturn(frame2);

        try (MockedStatic<BiCache> cache = mockStatic(BiCache.class)) {
            listener.push();

            // 未选中门店: 推纯真实帧, 不走 overlay 不清缓存
            verify(registry).broadcast(STORE_1, real1);
            verify(storeDisplayDomain, never()).overlayDataflow(real1);
            cache.verify(() -> BiCache.evict("bi:store:dataflow:" + ACCOUNT_A + ":" + STORE_1), never());

            // 选中门店: 叠演示后推帧
            verify(registry).broadcast(STORE_2, frame2);
        }
    }
}
