package com.newzkl.platform.plugin.bi.model.dto;

import lombok.Data;

import java.io.Serializable;

/**
 * MMT 排行商品当前资料
 */
@Data
public class MmtSpuBrief implements Serializable {

    /** 商品 SPU 主键 */
    private Long spuId;

    /** 商品名称 */
    private String name;

    /** 商品图片 */
    private String image;
}
