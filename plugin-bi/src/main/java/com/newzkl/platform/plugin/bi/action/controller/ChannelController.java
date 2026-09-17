package com.newzkl.platform.plugin.bi.action.controller;

import com.newzkl.platform.base.common.core.model.res.PlatformResult;
import com.newzkl.platform.plugin.bi.application.service.ChannelService;
import com.newzkl.platform.plugin.bi.model.res.channel.ChannelOrderTodoRes;
import com.newzkl.platform.plugin.bi.model.res.channel.HomeOverviewRes;
import com.newzkl.platform.plugin.bi.model.res.channel.TradeTrendItemRes;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

/**
 * 渠道商BI控制器
 */
@RestController("biChannelController")
@RequestMapping("/bi/channel")
@RequiredArgsConstructor
public class ChannelController {

    private final ChannelService biAppService;

    /** 渠道商 HOME 总览 */
    @PostMapping("/home")
    public PlatformResult<HomeOverviewRes> home() {
        return PlatformResult.success(biAppService.channelHome());
    }

    /** 渠道商本周交易走势(周一~周日, 逐日销售额/订单数) */
    @PostMapping("/weekTrend")
    public PlatformResult<List<TradeTrendItemRes>> weekTrend() {
        return PlatformResult.success(biAppService.channelWeekTrend());
    }

    /** 渠道商本月交易走势(1~N 日, 逐日销售额/订单数) */
    @PostMapping("/monthTrend")
    public PlatformResult<List<TradeTrendItemRes>> monthTrend() {
        return PlatformResult.success(biAppService.channelMonthTrend());
    }

    /** 渠道商订单 TODO(待发货/售后待处理) */
    @PostMapping("/orderTodo")
    public PlatformResult<ChannelOrderTodoRes> orderTodo() {
        return PlatformResult.success(biAppService.channelOrderTodo());
    }
}
