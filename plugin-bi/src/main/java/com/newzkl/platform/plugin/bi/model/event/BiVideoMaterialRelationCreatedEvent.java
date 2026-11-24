package com.newzkl.platform.plugin.bi.model.event;

import lombok.Data;

import java.io.Serializable;
import java.time.LocalDateTime;
import java.util.List;

/**
 * 业务素材关系新增事件
 */
@Data
public class BiVideoMaterialRelationCreatedEvent implements Serializable {

    /**
     * 供应商账号主键
     */
    private Long supplierId;

    /**
     * 业务发生时间
     */
    private LocalDateTime occurredAt;

    /**
     * 本次真实新增的素材商品关系
     */
    private List<BiVideoMaterialRelationItem> relations;
}
