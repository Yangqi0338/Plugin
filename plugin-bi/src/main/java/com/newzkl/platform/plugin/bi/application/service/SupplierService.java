package com.newzkl.platform.plugin.bi.application.service;

import com.newzkl.platform.plugin.bi.model.req.goods.GoodsSalesReq;
import com.newzkl.platform.plugin.bi.model.req.supplier.SupplierGoodsSalesRankReq;
import com.newzkl.platform.plugin.bi.model.res.goods.GoodsSalesItemRes;
import com.newzkl.platform.plugin.bi.model.res.supplier.GoodsSalesRankItemRes;
import com.newzkl.platform.plugin.bi.model.res.supplier.HomeOverviewRes;
import com.newzkl.platform.plugin.bi.model.res.supplier.SettleTrendItemRes;
import com.newzkl.platform.plugin.bi.model.res.supplier.TodoOverviewRes;

import java.util.List;

public interface SupplierService {
	HomeOverviewRes supplierHome();

	/** 供应商待办总览(5 项当前存量) */
	TodoOverviewRes supplierTodo();

	/** 供应商供货结算趋势, 独立接口; 区间固定近 12 个自然月(后端装配, 不接受前端入参) */
	List<SettleTrendItemRes> supplierSettleTrend();

	/** 供应商商品销售排行(前 10), sortBy 决定按销售额(默认)或销量排序 */
	List<GoodsSalesRankItemRes> supplierGoodsSalesRank(SupplierGoodsSalesRankReq req);

	/**
	 * 供应商每个商品(SPU)的总销量/金额
	 *
	 * @param req 排序/粒度/条数请求(可空)
	 * @return 商品销售项列表(按当前登录供应商隔离)
	 */
	List<GoodsSalesItemRes> supplierGoodsSales(GoodsSalesReq req);
}
