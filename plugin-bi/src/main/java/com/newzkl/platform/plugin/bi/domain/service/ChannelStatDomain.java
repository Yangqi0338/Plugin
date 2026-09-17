package com.newzkl.platform.plugin.bi.domain.service;

import com.newzkl.platform.plugin.bi.model.query.ChannelHomeQuery;
import com.newzkl.platform.plugin.bi.model.res.channel.HomeOverviewRes;
import com.newzkl.platform.plugin.bi.model.res.channel.TradeTrendItemRes;

import java.util.List;

public interface ChannelStatDomain {
	/** 渠道商 HOME 总览(实时 SUM) */
	HomeOverviewRes home(ChannelHomeQuery query);

	/** 渠道商本周交易走势(周一到周日, 逐日销售额/订单数) */
	List<TradeTrendItemRes> weekTrend(ChannelHomeQuery query);

	/** 渠道商本月交易走势(1~N 日, 逐日销售额/订单数) */
	List<TradeTrendItemRes> monthTrend(ChannelHomeQuery query);
}