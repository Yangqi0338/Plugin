package com.newzkl.platform.plugin.bi.application.service;

import com.newzkl.platform.plugin.bi.model.req.goods.GoodsSalesReq;
import com.newzkl.platform.plugin.bi.model.res.channel.ChannelOrderTodoRes;
import com.newzkl.platform.plugin.bi.model.res.channel.HomeOverviewRes;
import com.newzkl.platform.plugin.bi.model.res.channel.TradeTrendItemRes;
import com.newzkl.platform.plugin.bi.model.res.goods.GoodsSalesItemRes;

import java.util.List;

public interface ChannelService {
	HomeOverviewRes channelHome();

	/** 渠道商本周交易走势(周一~周日, 逐日销售额/订单数) */
	List<TradeTrendItemRes> channelWeekTrend();

	/** 渠道商本月交易走势(1~N 日, 逐日销售额/订单数) */
	List<TradeTrendItemRes> channelMonthTrend();

	/** 渠道商订单 TODO(待发货/售后待处理) */
	ChannelOrderTodoRes channelOrderTodo();

	/**
	 * 渠道商铺货商品(按渠道商归属关联)的总销量/金额
	 *
	 * @param req 排序/粒度/条数请求(可空)
	 * @return 商品销售项列表(按当前登录渠道商隔离)
	 */
	List<GoodsSalesItemRes> channelGoodsSales(GoodsSalesReq req);

	/**
	 * 渠道商选品商品(SPU)的总销量/金额
	 *
	 * <p>与平台商品中心同口径(全局聚合), 不按渠道商归属过滤</p>
	 *
	 * @param req 排序/粒度/条数请求(可空)
	 * @return 商品销售项列表
	 */
	List<GoodsSalesItemRes> channelSelectionGoodsSales(GoodsSalesReq req);
}