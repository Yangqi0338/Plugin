package com.newzkl.platform.plugin.bi.model.event;

import lombok.Data;

import java.io.Serializable;
import java.time.LocalDateTime;

/**
 * 业务素材新增事件
 */
@Data
public class BiVideoMaterialCreatedEvent implements Serializable {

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
