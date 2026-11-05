package com.newzkl.platform.plugin.bi.model.req.supplier;

import com.newzkl.platform.plugin.bi.model.enums.SupplierOverviewPeriod;
import lombok.Data;

import java.io.Serializable;

/**
 * 供应商工作台总览请求
 */
@Data
public class SupplierOverviewReq implements Serializable {

    /**
     * 统计周期
     *
     * @ext 缺省今日
     */
    private SupplierOverviewPeriod period = SupplierOverviewPeriod.TODAY;
}
