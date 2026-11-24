package com.newzkl.platform.plugin.bi.domain.service;

import com.newzkl.platform.plugin.bi.model.event.BiVideoMaterialCreatedEvent;
import com.newzkl.platform.plugin.bi.model.event.BiVideoMaterialRelationCreatedEvent;
import com.newzkl.platform.plugin.bi.model.event.BiVideoReferenceCreatedEvent;

/**
 * 视频素材数量事实事件领域服务
 */
public interface VideoMaterialEventDomain {

    /**
     * 写入素材新增增量
     *
     * @param event 素材新增事件
     * @param eventId 本地消息 ID
     */
    void onMaterialCreated(BiVideoMaterialCreatedEvent event, String eventId);

    /**
     * 写入一次动作的真实新增关系增量
     *
     * @param event 关系新增事件
     * @param eventId 本地消息 ID
     */
    void onRelationsCreated(BiVideoMaterialRelationCreatedEvent event, String eventId);

    /**
     * 写入渠道视频引用增量
     *
     * @param event 视频引用事件
     * @param eventId 本地消息 ID
     */
    void onVideoReferenceCreated(BiVideoReferenceCreatedEvent event, String eventId);
}
