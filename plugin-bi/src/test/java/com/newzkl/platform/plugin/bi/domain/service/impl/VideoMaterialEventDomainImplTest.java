package com.newzkl.platform.plugin.bi.domain.service.impl;

import com.newzkl.platform.base.common.ddd.model.enums.account.AccountEnum;
import com.newzkl.platform.plugin.bi.domain.service.BiEventWriteDomain;
import com.newzkl.platform.plugin.bi.infrastructure.entity.BIBaseDO;
import com.newzkl.platform.plugin.bi.infrastructure.entity.supplier.VideoMaterialDO;
import com.newzkl.platform.plugin.bi.model.enums.BiEventType;
import com.newzkl.platform.plugin.bi.model.event.BiVideoMaterialCreatedEvent;
import com.newzkl.platform.plugin.bi.model.event.BiVideoMaterialRelationCreatedEvent;
import com.newzkl.platform.plugin.bi.model.event.BiVideoMaterialRelationItem;
import com.newzkl.platform.plugin.bi.model.event.BiVideoReferenceCreatedEvent;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;

import java.time.LocalDateTime;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;

class VideoMaterialEventDomainImplTest {

    private static final LocalDateTime OCCURRED_AT = LocalDateTime.of(2026, 11, 23, 10, 30);

    private final BiEventWriteDomain eventWriteDomain = mock(BiEventWriteDomain.class);
    private final VideoMaterialEventDomainImpl domain = new VideoMaterialEventDomainImpl(eventWriteDomain);

    @Test
    void materialCreatedWritesOneMaterialDelta() {
        BiVideoMaterialCreatedEvent event = new BiVideoMaterialCreatedEvent();
        event.setMaterialId(11L);
        event.setSupplierId(7L);
        event.setOccurredAt(OCCURRED_AT);

        domain.onMaterialCreated(event, "message-1");

        VideoMaterialDO row = captureOne(7L, 11L, BiEventType.VIDEO_MATERIAL_CREATED, "message-1");
        assertThat(row.getMaterialId()).isEqualTo(11L);
        assertThat(row.getMaterialCount()).isEqualTo(1L);
    }

    @Test
    void relationEventWritesOneRowPerRelationWithStableEventSuffix() {
        BiVideoMaterialRelationCreatedEvent event = new BiVideoMaterialRelationCreatedEvent();
        event.setSupplierId(7L);
        event.setOccurredAt(OCCURRED_AT);
        event.setRelations(List.of(relation(11L, 9L), relation(12L, 9L)));

        domain.onRelationsCreated(event, "message-2");

        ArgumentCaptor<BIBaseDO> rows = ArgumentCaptor.forClass(BIBaseDO.class);
        ArgumentCaptor<Long> factIds = ArgumentCaptor.forClass(Long.class);
        ArgumentCaptor<String> eventIds = ArgumentCaptor.forClass(String.class);
        verify(eventWriteDomain, times(2)).write(rows.capture(), eq(AccountEnum.Client.SUPPLIER), eq(7L),
                factIds.capture(), eq(BiEventType.VIDEO_MATERIAL_RELATION_CREATED), eq(OCCURRED_AT), eventIds.capture());
        assertThat(factIds.getAllValues()).containsExactly(11L, 12L);
        assertThat(eventIds.getAllValues()).containsExactly("message-2:11:9", "message-2:12:9");
        assertThat(rows.getAllValues()).extracting(row -> ((VideoMaterialDO) row).getMaterialId())
                .containsExactly(11L, 12L);
        assertThat(rows.getAllValues()).allSatisfy(row ->
                assertThat(((VideoMaterialDO) row).getRelationCount()).isEqualTo(1L));
    }

    @Test
    void videoReferenceWritesBothDimensionsAndReferenceDelta() {
        BiVideoReferenceCreatedEvent event = new BiVideoReferenceCreatedEvent();
        event.setVideoId(51L);
        event.setMaterialId(11L);
        event.setSupplierId(7L);
        event.setOccurredAt(OCCURRED_AT);

        domain.onVideoReferenceCreated(event, "message-3");

        VideoMaterialDO row = captureOne(7L, 51L, BiEventType.VIDEO_REFERENCE_CREATED, "message-3");
        assertThat(row.getVideoId()).isEqualTo(51L);
        assertThat(row.getMaterialId()).isEqualTo(11L);
        assertThat(row.getVideoReferenceCount()).isEqualTo(1L);
    }

    private VideoMaterialDO captureOne(Long supplierId, Long factId, BiEventType eventType, String eventId) {
        ArgumentCaptor<BIBaseDO> row = ArgumentCaptor.forClass(BIBaseDO.class);
        verify(eventWriteDomain).write(row.capture(), eq(AccountEnum.Client.SUPPLIER), eq(supplierId), eq(factId),
                eq(eventType), eq(OCCURRED_AT), eq(eventId));
        return (VideoMaterialDO) row.getValue();
    }

    private BiVideoMaterialRelationItem relation(Long materialId, Long spuId) {
        BiVideoMaterialRelationItem item = new BiVideoMaterialRelationItem();
        item.setMaterialId(materialId);
        item.setBizId(spuId);
        return item;
    }
}
