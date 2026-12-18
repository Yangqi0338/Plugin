package com.newzkl.platform.plugin.bi.action.controller;

import com.newzkl.platform.base.common.ddd.model.auth.SecurityUtils;
import com.newzkl.platform.plugin.bi.action.stream.StoreStatSseRegistry;
import com.newzkl.platform.plugin.bi.application.service.StoreDatasetService;
import com.newzkl.platform.plugin.bi.application.service.StoreService;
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
import org.springframework.web.servlet.mvc.method.annotation.SseEmitter;

import static org.junit.jupiter.api.Assertions.assertSame;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.mockito.Mockito.mockStatic;

/**
 * {@link StoreController} SSE 首帧口径纯 Mockito 单测(不起 Spring)
 *
 * <p>钉死决策 3「非选中门店纯真实」在首帧的落点:选中门店首帧叠演示值,
 * 非选中门店首帧推纯真实帧不走 overlay</p>
 *
 * @author noah
 */
@ExtendWith(MockitoExtension.class)
@MockitoSettings(strictness = Strictness.LENIENT)
@DisplayName("门店经营数据流 SSE 首帧口径")
class StoreControllerStreamTest {

    private static final Long STORE_ID = 66L;
    private static final Long ACCOUNT_ID = 7L;

    @Mock
    private StoreStatSseRegistry registry;

    @Mock
    private StoreStatDomain storeStatDomain;

    @Mock
    private StoreDisplayDomain storeDisplayDomain;

    private StoreController controller;

    @BeforeEach
    void setUp() {
        controller = new StoreController(mock(StoreService.class), mock(StoreDatasetService.class),
                registry, storeStatDomain, storeDisplayDomain);
    }

    @Test
    @DisplayName("选中门店: 首帧叠演示值推帧")
    void streamOverlaysFrameForSelectedStore() {
        SseEmitter emitter = new SseEmitter();
        when(registry.register(STORE_ID, ACCOUNT_ID)).thenReturn(emitter);
        StoreDataflowRes real = new StoreDataflowRes();
        when(storeStatDomain.dataflow(ACCOUNT_ID, STORE_ID)).thenReturn(real);
        when(storeDisplayDomain.isSelectedStore(STORE_ID)).thenReturn(true);
        StoreDataflowRes frame = new StoreDataflowRes();
        when(storeDisplayDomain.overlayDataflow(real)).thenReturn(frame);

        try (MockedStatic<SecurityUtils> security = mockStatic(SecurityUtils.class)) {
            security.when(SecurityUtils::getAccountId).thenReturn(ACCOUNT_ID);

            assertSame(emitter, controller.stream(STORE_ID));
        }

        verify(registry).sendTo(emitter, frame);
    }

    @Test
    @DisplayName("非选中门店: 首帧推纯真实帧, 不走 overlay")
    void streamSendsPureRealFrameForUnselectedStore() {
        SseEmitter emitter = new SseEmitter();
        when(registry.register(STORE_ID, ACCOUNT_ID)).thenReturn(emitter);
        StoreDataflowRes real = new StoreDataflowRes();
        when(storeStatDomain.dataflow(ACCOUNT_ID, STORE_ID)).thenReturn(real);
        when(storeDisplayDomain.isSelectedStore(STORE_ID)).thenReturn(false);

        try (MockedStatic<SecurityUtils> security = mockStatic(SecurityUtils.class)) {
            security.when(SecurityUtils::getAccountId).thenReturn(ACCOUNT_ID);

            assertSame(emitter, controller.stream(STORE_ID));
        }

        verify(registry).sendTo(emitter, real);
        verify(storeDisplayDomain, never()).overlayDataflow(real);
    }

    @Test
    @DisplayName("聚合结果为 null 时不推首帧, 连接保持")
    void streamSkipsFirstFrameWhenAggregationNull() {
        SseEmitter emitter = new SseEmitter();
        when(registry.register(anyLong(), anyLong())).thenReturn(emitter);
        when(storeStatDomain.dataflow(anyLong(), anyLong())).thenReturn(null);

        try (MockedStatic<SecurityUtils> security = mockStatic(SecurityUtils.class)) {
            security.when(SecurityUtils::getAccountId).thenReturn(ACCOUNT_ID);

            assertSame(emitter, controller.stream(STORE_ID));
        }

        verify(registry, never()).sendTo(any(), any());
    }
}
