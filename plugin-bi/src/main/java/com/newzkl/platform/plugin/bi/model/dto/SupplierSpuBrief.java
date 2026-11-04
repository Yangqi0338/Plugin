package com.newzkl.platform.plugin.bi.model.dto;

import lombok.Data;

/** 供应商品展示快照(名称/图片, 查询侧回查) */
@Data
public class SupplierSpuBrief {

    /** SPU 主键 */
    private Long spuId;

    /** 商品名称 */
    private String spuName;

    /** 商品主图 */
    private String spuImg;
}
