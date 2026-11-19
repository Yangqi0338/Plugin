package com.newzkl.platform.plugin.bi.model.req.supplier;

import jakarta.validation.constraints.AssertTrue;
import lombok.Data;

/**
 * 供应商视频素材总览请求
 */
@Data
public class SupplierVideoMaterialOverviewReq {

    /**
     * 统计天数
     * @ext 仅支持 7 或 30，缺省 7
     */
    private Integer days = 7;

    /**
     * 校验统计周期
     *
     * @return 是否为支持的统计周期
     */
    @AssertTrue(message = "统计天数仅支持7或30")
    public boolean isDaysValid() {
        return days == null || days == 7 || days == 30;
    }
}
