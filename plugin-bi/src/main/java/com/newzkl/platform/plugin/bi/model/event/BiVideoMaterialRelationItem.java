package com.newzkl.platform.plugin.bi.model.event;

import lombok.Data;

import java.io.Serializable;

/**
 * 业务素材关系
 */
@Data
public class BiVideoMaterialRelationItem implements Serializable {

    /**
     * 素材主键
     */
    private Long materialId;

    /**
     * 关联业务对象主键
     */
    private Long bizId;
}
