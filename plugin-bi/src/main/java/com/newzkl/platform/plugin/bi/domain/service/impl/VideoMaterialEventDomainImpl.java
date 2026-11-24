package com.newzkl.platform.plugin.bi.domain.service.impl;

import cn.hutool.core.collection.CollUtil;
import cn.hutool.core.util.StrUtil;
import com.newzkl.platform.base.common.ddd.model.enums.account.AccountEnum;
import com.newzkl.platform.plugin.bi.domain.service.BiEventWriteDomain;
import com.newzkl.platform.plugin.bi.domain.service.VideoMaterialEventDomain;
import com.newzkl.platform.plugin.bi.infrastructure.entity.supplier.VideoMaterialDO;
import com.newzkl.platform.plugin.bi.model.enums.BiEventType;
import com.newzkl.platform.plugin.bi.model.event.BiVideoMaterialCreatedEvent;
import com.newzkl.platform.plugin.bi.model.event.BiVideoMaterialRelationCreatedEvent;
import com.newzkl.platform.plugin.bi.model.event.BiVideoMaterialRelationItem;
import com.newzkl.platform.plugin.bi.model.event.BiVideoReferenceCreatedEvent;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import java.time.LocalDateTime;
import java.util.HashSet;
import java.util.Set;

/**
 * 视频素材数量事实事件领域实现
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class VideoMaterialEventDomainImpl implements VideoMaterialEventDomain {

    private final BiEventWriteDomain eventWriteDomain;

    @Override
    public void onMaterialCreated(BiVideoMaterialCreatedEvent event, String eventId) {
        if (event == null || !valid(event.getSupplierId(), event.getMaterialId(), event.getOccurredAt(), eventId)) {
            log.warn("[BI][supplier] 业务素材新增事件缺少归属、素材、时间或事件ID, 跳过");
            return;
        }
        VideoMaterialDO row = new VideoMaterialDO();
        row.setMaterialId(event.getMaterialId());
        row.setMaterialCount(1L);
        eventWriteDomain.write(row, AccountEnum.Client.SUPPLIER, event.getSupplierId(), event.getMaterialId(),
                BiEventType.VIDEO_MATERIAL_CREATED, event.getOccurredAt(), eventId);
    }

    @Override
    public void onRelationsCreated(BiVideoMaterialRelationCreatedEvent event, String eventId) {
        if (event == null || event.getSupplierId() == null || event.getOccurredAt() == null
                || StrUtil.isBlank(eventId) || CollUtil.isEmpty(event.getRelations())) {
            log.warn("[BI][supplier] 业务素材关系事件缺少归属、关系、时间或事件ID, 跳过");
            return;
        }
        Set<String> relationKeys = new HashSet<>();
        for (BiVideoMaterialRelationItem item : event.getRelations()) {
            if (item == null || item.getMaterialId() == null || item.getBizId() == null) {
                log.warn("[BI][supplier] 业务素材关系缺少素材或业务对象, 跳过该关系");
                continue;
            }
            String suffix = item.getMaterialId() + ":" + item.getBizId();
            if (!relationKeys.add(suffix)) {
                continue;
            }
            VideoMaterialDO row = new VideoMaterialDO();
            row.setMaterialId(item.getMaterialId());
            row.setRelationCount(1L);
            eventWriteDomain.write(row, AccountEnum.Client.SUPPLIER, event.getSupplierId(), item.getMaterialId(),
                    BiEventType.VIDEO_MATERIAL_RELATION_CREATED, event.getOccurredAt(), eventId + ":" + suffix);
        }
    }

    @Override
    public void onVideoReferenceCreated(BiVideoReferenceCreatedEvent event, String eventId) {
        if (event == null || !valid(event.getSupplierId(), event.getMaterialId(), event.getOccurredAt(), eventId)
                || event.getVideoId() == null) {
            log.warn("[BI][supplier] 渠道视频引用事件缺少归属、双维度、时间或事件ID, 跳过");
            return;
        }
        VideoMaterialDO row = new VideoMaterialDO();
        row.setVideoId(event.getVideoId());
        row.setMaterialId(event.getMaterialId());
        row.setVideoReferenceCount(1L);
        eventWriteDomain.write(row, AccountEnum.Client.SUPPLIER, event.getSupplierId(), event.getVideoId(),
                BiEventType.VIDEO_REFERENCE_CREATED, event.getOccurredAt(), eventId);
    }

    private boolean valid(Long supplierId, Long materialId, LocalDateTime occurredAt, String eventId) {
        return supplierId != null && materialId != null && occurredAt != null && StrUtil.isNotBlank(eventId);
    }
}
