package com.newzkl.platform.plugin.bi.domain.service.impl;

import com.newzkl.platform.base.biz.content.domain.video.VideoDomain;
import com.newzkl.platform.base.biz.content.model.entity.VideoStatContextDTO;
import com.newzkl.platform.base.common.core.model.constants.TokenConstants;
import com.newzkl.platform.base.common.core.utils.spring.SecurityContextHolder;
import com.newzkl.platform.base.common.ddd.model.enums.account.AccountEnum;
import com.newzkl.platform.plugin.bi.action.config.BiProperties;
import com.newzkl.platform.plugin.bi.domain.adapt.api.StoreContextApi;
import com.newzkl.platform.plugin.bi.domain.adapt.api.SupplierGoodsApi;
import com.newzkl.platform.plugin.bi.domain.service.BiEventWriteDomain;
import com.newzkl.platform.plugin.bi.infrastructure.entity.BIBaseDO;
import com.newzkl.platform.plugin.bi.infrastructure.entity.supplier.UvDO;
import com.newzkl.platform.plugin.bi.infrastructure.entity.supplier.VideoMaterialDO;
import com.newzkl.platform.plugin.bi.model.enums.BiClientEventGroup;
import com.newzkl.platform.plugin.bi.model.enums.BiClientEventType;
import com.newzkl.platform.plugin.bi.model.enums.BiEventType;
import com.newzkl.platform.plugin.bi.model.req.BiEventReportReq;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.time.LocalDateTime;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class BiClientEventDomainImplSpuVideoTest {

    private static final long SPU_ID = 100L;
    private static final long SUPPLIER_ID = 11L;
    private static final long VISITOR_ID = 9L;
    private static final long MATERIAL_ID = 55L;
    private static final long VIDEO_ID = 77L;
    private static final LocalDateTime OCCURRED_AT = LocalDateTime.of(2025, 3, 1, 10, 30);

    @Mock
    private SupplierGoodsApi supplierGoodsApi;
    @Mock
    private StoreContextApi storeContextApi;
    @Mock
    private BiEventWriteDomain eventWriteDomain;
    @Mock
    private VideoDomain videoDomain;

    private BiClientEventDomainImpl domain;
    private double effectiveRatio;
    private double completionRatio;

    @BeforeEach
    void setUp() {
        SecurityContextHolder.set(TokenConstants.DETAILS_CLIENT, AccountEnum.Client.USER.getCode());
        SecurityContextHolder.set(TokenConstants.DETAILS_ACCOUNT_ID, String.valueOf(VISITOR_ID));
        domain = new BiClientEventDomainImpl(supplierGoodsApi, storeContextApi, eventWriteDomain, videoDomain);
        effectiveRatio = BiProperties.videoMaterialEffectivePlayRatio;
        completionRatio = BiProperties.videoMaterialCompletionRatio;
        BiProperties.videoMaterialEffectivePlayRatio = 0.5;
        BiProperties.videoMaterialCompletionRatio = 0.9;
        when(videoDomain.statContext(VIDEO_ID)).thenReturn(statContext());
    }

    @AfterEach
    void tearDown() {
        BiProperties.videoMaterialEffectivePlayRatio = effectiveRatio;
        BiProperties.videoMaterialCompletionRatio = completionRatio;
        SecurityContextHolder.remove();
    }

    @Test
    void playWritesPvUvAndBothDimensions() {
        domain.report(request(BiClientEventType.VIDEO_PLAY));

        VideoMaterialDO row = captureSingle(BiEventType.VIDEO_PLAY, "VIDEO_PLAY:77:session-1");
        assertThat(row.getVideoId()).isEqualTo(VIDEO_ID);
        assertThat(row.getMaterialId()).isEqualTo(MATERIAL_ID);
        assertThat(row.getVisitorId()).isEqualTo("9");
        assertThat(row.getPlayPv()).isEqualTo(1L);
    }

    @Test
    void pauseWritesEffectivePlayUsingServerDurationAndCumulativeWatchTime() {
        BiEventReportReq req = request(BiClientEventType.VIDEO_PAUSE);
        req.setWatchDuration(60);
        req.setPlayPosition(30);

        domain.report(req);

        VideoMaterialDO row = captureSingle(BiEventType.VIDEO_PAUSE, "VIDEO_EFFECTIVE:77:session-1");
        assertThat(row.getEffectivePlayCount()).isEqualTo(1L);
        assertThat(row.getVideoId()).isEqualTo(VIDEO_ID);
        assertThat(row.getMaterialId()).isEqualTo(MATERIAL_ID);
    }

    @Test
    void exitWritesCompletionOnlyWhenPlayerNaturallyEnded() {
        BiEventReportReq req = request(BiClientEventType.VIDEO_EXIT);
        req.setWatchDuration(100);
        req.setPlayPosition(100);
        req.setEnded(true);

        domain.report(req);

        ArgumentCaptor<BIBaseDO> rows = ArgumentCaptor.forClass(BIBaseDO.class);
        verify(eventWriteDomain).write(rows.capture(), eq(AccountEnum.Client.SUPPLIER), eq(SUPPLIER_ID),
                eq(VIDEO_ID), eq(BiEventType.VIDEO_EXIT), eq(OCCURRED_AT), eq("VIDEO_EFFECTIVE:77:session-1"));
        verify(eventWriteDomain).write(rows.capture(), eq(AccountEnum.Client.SUPPLIER), eq(SUPPLIER_ID),
                eq(VIDEO_ID), eq(BiEventType.VIDEO_EXIT), eq(OCCURRED_AT), eq("VIDEO_FINISH:77:session-1"));
        VideoMaterialDO effective = (VideoMaterialDO) rows.getAllValues().get(0);
        VideoMaterialDO finished = (VideoMaterialDO) rows.getAllValues().get(1);
        assertThat(effective.getEffectivePlayCount()).isEqualTo(1L);
        assertThat(finished.getFinishedPlayCount()).isEqualTo(1L);
    }

    @Test
    void exposureWritesBothDimensions() {
        domain.report(request(BiClientEventType.SPU_VIDEO_GOODS_EXPOSURE));

        VideoMaterialDO row = captureSingle(BiEventType.SPU_VIDEO_GOODS_EXPOSURE,
                "SPU_VIDEO_GOODS_EXPOSURE:77:session-1");
        assertThat(row.getExposureCount()).isEqualTo(1L);
        assertThat(row.getVideoId()).isEqualTo(VIDEO_ID);
        assertThat(row.getMaterialId()).isEqualTo(MATERIAL_ID);
    }

    @Test
    void videoGoodsVisitWritesClickAndKeepsGoodsUv() {
        when(supplierGoodsApi.supplierId(SPU_ID)).thenReturn(SUPPLIER_ID);

        domain.report(request(BiClientEventType.GOODS_VISIT));

        ArgumentCaptor<BIBaseDO> rows = ArgumentCaptor.forClass(BIBaseDO.class);
        verify(eventWriteDomain).write(rows.capture(), eq(AccountEnum.Client.SUPPLIER), eq(SUPPLIER_ID),
                eq(SPU_ID), eq(BiEventType.SUPPLIER_UV_VISIT), eq(OCCURRED_AT),
                eq("visit:11:2025-03-01:9"));
        verify(eventWriteDomain).write(rows.capture(), eq(AccountEnum.Client.SUPPLIER), eq(SUPPLIER_ID),
                eq(VIDEO_ID), eq(BiEventType.GOODS_VISIT), eq(OCCURRED_AT), eq("GOODS_VISIT:77:session-1"));
        VideoMaterialDO click = (VideoMaterialDO) rows.getAllValues().get(1);
        assertThat(click.getProductClickCount()).isEqualTo(1L);
        assertThat(click.getVideoId()).isEqualTo(VIDEO_ID);
        assertThat(click.getMaterialId()).isEqualTo(MATERIAL_ID);
        assertThat(rows.getAllValues().get(0)).isInstanceOf(UvDO.class);
    }

    private VideoMaterialDO captureSingle(BiEventType eventType, String eventId) {
        ArgumentCaptor<BIBaseDO> row = ArgumentCaptor.forClass(BIBaseDO.class);
        verify(eventWriteDomain).write(row.capture(), eq(AccountEnum.Client.SUPPLIER), eq(SUPPLIER_ID),
                eq(VIDEO_ID), eq(eventType), eq(OCCURRED_AT), eq(eventId));
        return (VideoMaterialDO) row.getValue();
    }

    private VideoStatContextDTO statContext() {
        VideoStatContextDTO context = new VideoStatContextDTO();
        context.setVideoId(VIDEO_ID);
        context.setMaterialId(MATERIAL_ID);
        context.setSpuId(SPU_ID);
        context.setSupplierId(SUPPLIER_ID);
        context.setDurationMs(100_000);
        return context;
    }

    private BiEventReportReq request(BiClientEventType eventType) {
        BiEventReportReq req = new BiEventReportReq();
        req.setEventType(eventType);
        req.setEventGroup(BiClientEventGroup.SPU_VIDEO);
        req.setVideoId(VIDEO_ID);
        req.setSessionId("session-1");
        req.setEventTime(OCCURRED_AT);
        return req;
    }
}
