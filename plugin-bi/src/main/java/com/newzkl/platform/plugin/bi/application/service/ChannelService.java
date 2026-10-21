package com.newzkl.platform.plugin.bi.application.service;

import com.newzkl.platform.plugin.bi.model.res.channel.ChannelOrderTodoRes;
import com.newzkl.platform.plugin.bi.model.res.channel.HomeOverviewRes;
import com.newzkl.platform.plugin.bi.model.res.channel.TradeTrendItemRes;

import java.util.List;

public interface ChannelService {
	HomeOverviewRes channelHome();

	/** 渠道商本周交易走势(周一~周日, 逐日销售额/订单数) */
	List<TradeTrendItemRes> channelWeekTrend();

	/** 渠道商本月交易走势(1~N 日, 逐日销售额/订单数) */
	List<TradeTrendItemRes> channelMonthTrend();

	/** 渠道商订单 TODO(待发货/售后待处理) */
	ChannelOrderTodoRes channelOrderTodo();

}