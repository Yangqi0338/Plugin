package com.newzkl.platform.plugin.bi.application.service;

import com.newzkl.platform.plugin.bi.model.req.supplier.SupplierGoodsSalesRankReq;
import com.newzkl.platform.plugin.bi.model.req.supplier.SupplierSettleTrendReq;
import com.newzkl.platform.plugin.bi.model.res.supplier.GoodsSalesRankItemRes;
import com.newzkl.platform.plugin.bi.model.res.supplier.HomeOverviewRes;
import com.newzkl.platform.plugin.bi.model.res.supplier.SettleTrendItemRes;
import com.newzkl.platform.plugin.bi.model.res.supplier.TodoOverviewRes;

import java.util.List;

public interface SupplierService {
	HomeOverviewRes supplierHome();

	/** 供应商待办总览(5 项当前存量) */
	TodoOverviewRes supplierTodo();

	/** 供应商供货结算趋势(万元), 独立接口; 区间取请求值, 缺省由本层装配(近 12 个自然月) */
	List<SettleTrendItemRes> supplierSettleTrend(SupplierSettleTrendReq req);

	/** 供应商商品销售排行(前 10), sortBy 决定按销售额(默认)或销量排序 */
	List<GoodsSalesRankItemRes> supplierGoodsSalesRank(SupplierGoodsSalesRankReq req);
}
