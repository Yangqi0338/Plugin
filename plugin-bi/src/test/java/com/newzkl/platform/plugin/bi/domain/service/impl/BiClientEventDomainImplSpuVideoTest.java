package com.newzkl.platform.plugin.bi.domain.service.impl;

import com.newzkl.platform.base.common.core.model.constants.TokenConstants;
import com.newzkl.platform.base.common.core.utils.spring.SecurityContextHolder;
import com.newzkl.platform.base.common.ddd.model.enums.account.AccountEnum;
import com.newzkl.platform.plugin.bi.action.config.BiProperties;
import com.newzkl.platform.plugin.bi.domain.adapt.api.SupplierGoodsApi;
import com.newzkl.platform.plugin.bi.domain.service.BiEventWriteDomain;
import com.newzkl.platform.plugin.bi.infrastructure.entity.BIBaseDO;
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
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.lenient;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class BiClientEventDomainImplSpuVideoTest {

    private static final long SPU_ID = 100L;
    private static final long SUPPLIER_ID = 11L;
    private static final long VISITOR_ID = 9L;
    private static final long MATERIAL_ID = 55L;
    private static final LocalDateTime OCCURRED_AT = LocalDateTime.of(2025, 3, 1, 10, 30);

    @Mock
    private SupplierGoodsApi supplierGoodsApi;
    @Mock
    private BiEventWriteDomain eventWriteDomain;

    private BiClientEventDomainImpl domain;
    private double effectiveRatio;
    private double completionRatio;

    @BeforeEach
    void setUp() {
        SecurityContextHolder.set(TokenConstants.DETAILS_CLIENT, AccountEnum.Client.USER.getCode());
        SecurityContextHolder.set(TokenConstants.DETAILS_ACCOUNT_ID, String.valueOf(VISITOR_ID));
        domain = new BiClientEventDomainImpl(supplierGoodsApi, eventWriteDomain);
        effectiveRatio = BiProperties.videoMaterialEffectivePlayRatio;
        completionRatio = BiProperties.videoMaterialCompletionRatio;
        BiProperties.videoMaterialEffectivePlayRatio = 0.5;
        BiProperties.videoMaterialCompletionRatio = 0.9;
        lenient().when(supplierGoodsApi.supplierId(SPU_ID)).thenReturn(SUPPLIER_ID);
    }

    @AfterEach
    void tearDown() {
        BiProperties.videoMaterialEffectivePlayRatio = effectiveRatio;
        BiProperties.videoMaterialCompletionRatio = completionRatio;
        SecurityContextHolder.remove();
    }

    @Test
    void spuVideoEventTypesDeclareTheirGroup() {
        assertThat(BiClientEventType.SPU_VIDEO_PLAY.getEventGroup())
                .isEqualTo(BiClientEventGroup.SPU_VIDEO);
    }

    @Test
    void playWritesPvUvAndEffectivePlayWhenThresholdReached() {
        BiEventReportReq req = playRequest(60, 100_000);
        assertThat(cn.hutool.core.util.StrUtil.isBlank(req.getSessionId())).isFalse();
        domain.report(req);

        VideoMaterialDO row = captureSingle(BiEventType.SPU_VIDEO_PLAY, "SPU_VIDEO_PLAY:55:session-1");
        assertThat(row.getMaterialId()).isEqualTo(MATERIAL_ID);
        assertThat(row.getVisitorId()).isEqualTo("9");
        assertThat(row.getPlayPv()).isEqualTo(1L);
        assertThat(row.getEffectivePlayCount()).isEqualTo(1L);
        assertThat(row.getFinishedPlayCount()).isNull();
    }

    @Test
    void playAtFullProgressAlsoWritesCompletion() {
        domain.report(playRequest(100, 100_000));

        VideoMaterialDO row = captureSingle(BiEventType.SPU_VIDEO_PLAY, "SPU_VIDEO_PLAY:55:session-1");
        assertThat(row.getPlayPv()).isEqualTo(1L);
        assertThat(row.getEffectivePlayCount()).isEqualTo(1L);
        assertThat(row.getFinishedPlayCount()).isEqualTo(1L);
    }

    @Test
    void exposureClickAndCommentWriteTheirDeltas() {
        domain.report(request(BiClientEventType.SPU_VIDEO_GOODS_EXPOSURE));
        domain.report(request(BiClientEventType.SPU_VIDEO_GOODS_CLICK));
        domain.report(request(BiClientEventType.SPU_VIDEO_COMMENT));

        ArgumentCaptor<BIBaseDO> rows = ArgumentCaptor.forClass(BIBaseDO.class);
        verify(eventWriteDomain).write(rows.capture(), eq(AccountEnum.Client.SUPPLIER), eq(SUPPLIER_ID),
                eq(MATERIAL_ID), eq(BiEventType.SPU_VIDEO_GOODS_EXPOSURE), eq(OCCURRED_AT),
                eq("SPU_VIDEO_GOODS_EXPOSURE:55:session-1"));
        verify(eventWriteDomain).write(rows.capture(), eq(AccountEnum.Client.SUPPLIER), eq(SUPPLIER_ID),
                eq(MATERIAL_ID), eq(BiEventType.SPU_VIDEO_GOODS_CLICK), eq(OCCURRED_AT),
                eq("SPU_VIDEO_GOODS_CLICK:55:session-1"));
        verify(eventWriteDomain).write(rows.capture(), eq(AccountEnum.Client.SUPPLIER), eq(SUPPLIER_ID),
                eq(MATERIAL_ID), eq(BiEventType.SPU_VIDEO_COMMENT), eq(OCCURRED_AT),
                eq("SPU_VIDEO_COMMENT:55:session-1"));
        List<VideoMaterialDO> values = rows.getAllValues().stream().map(VideoMaterialDO.class::cast).toList();
        assertThat(values.get(0).getExposureCount()).isEqualTo(1L);
        assertThat(values.get(1).getProductClickCount()).isEqualTo(1L);
        assertThat(values.get(2).getCommentCount()).isEqualTo(1L);
    }

    @Test
    void likeAndUnlikeUseVisitorIdempotencyAndOppositeDeltas() {
        domain.report(request(BiClientEventType.SPU_VIDEO_LIKE));
        domain.report(request(BiClientEventType.SPU_VIDEO_UNLIKE));

        ArgumentCaptor<BIBaseDO> rows = ArgumentCaptor.forClass(BIBaseDO.class);
        verify(eventWriteDomain).write(rows.capture(), eq(AccountEnum.Client.SUPPLIER), eq(SUPPLIER_ID),
                eq(MATERIAL_ID), eq(BiEventType.SPU_VIDEO_LIKE), eq(OCCURRED_AT), eq("SPU_VIDEO_LIKE:55:9"));
        verify(eventWriteDomain).write(rows.capture(), eq(AccountEnum.Client.SUPPLIER), eq(SUPPLIER_ID),
                eq(MATERIAL_ID), eq(BiEventType.SPU_VIDEO_UNLIKE), eq(OCCURRED_AT), eq("SPU_VIDEO_UNLIKE:55:9"));
        assertThat(((VideoMaterialDO) rows.getAllValues().get(0)).getLikeCount()).isEqualTo(1L);
        assertThat(((VideoMaterialDO) rows.getAllValues().get(1)).getLikeCount()).isEqualTo(-1L);
    }

    private VideoMaterialDO captureSingle(BiEventType eventType, String eventId) {
        ArgumentCaptor<BIBaseDO> row = ArgumentCaptor.forClass(BIBaseDO.class);
        verify(eventWriteDomain).write(row.capture(), eq(AccountEnum.Client.SUPPLIER), eq(SUPPLIER_ID),
                eq(MATERIAL_ID), eq(eventType), eq(OCCURRED_AT), eq(eventId));
        return (VideoMaterialDO) row.getValue();
    }

    private BiEventReportReq playRequest(int playPosition, int durationMs) {
        BiEventReportReq req = request(BiClientEventType.SPU_VIDEO_PLAY);
        req.setPlayPosition(playPosition);
        req.setDurationMs(durationMs);
        return req;
    }

    private BiEventReportReq request(BiClientEventType eventType) {
        BiEventReportReq req = new BiEventReportReq();
        req.setEventType(eventType);
        req.setMaterialId(MATERIAL_ID);
        req.setSpuId(SPU_ID);
        req.setSessionId("session-1");
        req.setEventTime(OCCURRED_AT);
        return req;
    }
}
