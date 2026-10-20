package com.newzkl.platform.plugin.bi.domain.service;

import com.newzkl.platform.plugin.bi.model.query.SupplierGoodsSalesQuery;
import com.newzkl.platform.plugin.bi.model.query.SupplierHomeQuery;
import com.newzkl.platform.plugin.bi.model.res.supplier.GoodsSalesRankItemRes;
import com.newzkl.platform.plugin.bi.model.res.supplier.HomeOverviewRes;
import com.newzkl.platform.plugin.bi.model.res.supplier.SettleTrendItemRes;
import com.newzkl.platform.plugin.bi.model.res.supplier.TodoOverviewRes;

import java.util.List;

public interface SupplierStatDomain {
	/** 供应商 HOME 总览(实时 SUM) */
	HomeOverviewRes home(SupplierHomeQuery query);
	
	/** 供应商待办总览(3 项当前存量, 直读订单/售后/工单业务事实表) */
	TodoOverviewRes todo(SupplierHomeQuery query);

	/** 供应商供货结算趋势(按月份; 只统计 query.startTime~endTime 闭区间整天内的结算行) */
	List<SettleTrendItemRes> settleTrend(SupplierHomeQuery query);

	/** 供应商商品销售排行(按销售额或销量取前 10) */
	List<GoodsSalesRankItemRes> goodsSalesRank(SupplierGoodsSalesQuery query);
}
