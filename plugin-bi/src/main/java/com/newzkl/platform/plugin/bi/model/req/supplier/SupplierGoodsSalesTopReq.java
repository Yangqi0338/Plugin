package com.newzkl.platform.plugin.bi.model.req.supplier;

import lombok.Data;

/** 商品销量 TOP5 请求 */
@Data
public class SupplierGoodsSalesTopReq {

    /** 天数: 7 或 30, 缺省 7 */
    private Integer days;
}
