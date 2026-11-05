package com.newzkl.platform.plugin.bi.model.req.supplier;

import com.newzkl.platform.plugin.bi.model.enums.SupplierGoodsSalesTopPeriod;
import lombok.Data;

import java.io.Serializable;

/**
 * 商品销量 TOP5 请求
 */
@Data
public class SupplierGoodsSalesTopReq implements Serializable {

    /**
     * 统计周期
     *
     * @ext 缺省近 7 天
     */
    private SupplierGoodsSalesTopPeriod period = SupplierGoodsSalesTopPeriod.LAST_7_DAYS;
}
