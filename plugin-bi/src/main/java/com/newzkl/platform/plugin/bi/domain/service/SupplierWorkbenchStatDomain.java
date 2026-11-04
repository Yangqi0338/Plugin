package com.newzkl.platform.plugin.bi.domain.service;

import com.newzkl.platform.plugin.bi.model.enums.SupplierOverviewPeriod;
import com.newzkl.platform.plugin.bi.model.res.supplier.SupplierDailySalesRes;
import com.newzkl.platform.plugin.bi.model.res.supplier.SupplierGoodsSalesTopItemRes;
import com.newzkl.platform.plugin.bi.model.res.supplier.SupplierWorkbenchCurrentRes;
import com.newzkl.platform.plugin.bi.model.res.supplier.SupplierWorkbenchOverviewRes;
import com.newzkl.platform.plugin.bi.model.res.supplier.SupplierWorkbenchTrendRes;

import java.util.List;

/**
 * 供应商工作台统计领域
 *
 * <p>主体隔离由应用层注入 supplierId; 账号为空 fail-closed 返回空结构</p>
 */
public interface SupplierWorkbenchStatDomain {

    /** 经营总览 */
    SupplierWorkbenchOverviewRes overview(Long supplierId, SupplierOverviewPeriod period);

    /** 当前值 */
    SupplierWorkbenchCurrentRes currentMetrics(Long supplierId);

    /** 本月/上月同期趋势 */
    SupplierWorkbenchTrendRes trend(Long supplierId);

    /** 商品销量 TOP5 */
    List<SupplierGoodsSalesTopItemRes> goodsSalesTop(Long supplierId, int days);

    /** 每日销售数据 */
    SupplierDailySalesRes dailySales(Long supplierId, int days, int pageNo, int pageSize);
}
