package com.newzkl.platform.plugin.bi.model.event;

import lombok.Data;

import java.io.Serializable;
import java.time.LocalDateTime;

/**
 * 渠道视频引用新增事件
 */
@Data
public class BiVideoReferenceCreatedEvent implements Serializable {

    /**
     * 视频主键
     */
    private Long videoId;

    /**
     * 素材主键
     */
    private Long materialId;

    /**
     * 供应商账号主键
     */
    private Long supplierId;

    /**
     * 业务发生时间
     */
    private LocalDateTime occurredAt;
}
