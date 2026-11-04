package com.newzkl.platform.plugin.bi.application.service;

import com.newzkl.platform.plugin.bi.model.req.supplier.SupplierDailySalesReq;
import com.newzkl.platform.plugin.bi.model.req.supplier.SupplierGoodsSalesTopReq;
import com.newzkl.platform.plugin.bi.model.req.supplier.SupplierOverviewReq;
import com.newzkl.platform.plugin.bi.model.res.supplier.SupplierDailySalesRes;
import com.newzkl.platform.plugin.bi.model.res.supplier.SupplierGoodsSalesTopItemRes;
import com.newzkl.platform.plugin.bi.model.res.supplier.SupplierWorkbenchCurrentRes;
import com.newzkl.platform.plugin.bi.model.res.supplier.SupplierWorkbenchOverviewRes;
import com.newzkl.platform.plugin.bi.model.res.supplier.SupplierWorkbenchTodoRes;
import com.newzkl.platform.plugin.bi.model.res.supplier.SupplierWorkbenchTrendRes;

import java.util.List;

/** 供应商工作台应用服务 */
public interface SupplierWorkbenchService {

    SupplierWorkbenchOverviewRes overview(SupplierOverviewReq req);

    SupplierWorkbenchCurrentRes currentMetrics();

    SupplierWorkbenchTrendRes trend();

    List<SupplierGoodsSalesTopItemRes> goodsSalesTop(SupplierGoodsSalesTopReq req);

    SupplierDailySalesRes dailySales(SupplierDailySalesReq req);

    SupplierWorkbenchTodoRes todo();
}
