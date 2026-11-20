package com.newzkl.platform.plugin.bi.model.res.supplier;

import com.fasterxml.jackson.annotation.JsonUnwrapped;
import com.newzkl.platform.base.biz.content.model.res.MaterialBizRes;
import com.newzkl.platform.plugin.bi.model.dto.VideoMaterialStatInfo;
import lombok.Data;
import lombok.EqualsAndHashCode;

/**
 * 供应商视频素材统计分页项
 */
@Data
@EqualsAndHashCode(callSuper = true)
public class SupplierVideoMaterialItemRes extends MaterialBizRes {

    /**
     * 素材累计统计
     */
    @JsonUnwrapped
    private VideoMaterialStatInfo statistics = new VideoMaterialStatInfo();
}
