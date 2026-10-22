package com.newzkl.platform.plugin.bi.action.controller;

import com.newzkl.platform.base.common.core.model.res.PlatformResult;
import com.newzkl.platform.base.common.ddd.action.auth.RoleLimit;
import com.newzkl.platform.base.common.ddd.model.enums.account.AccountEnum;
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
@RoleLimit(client = {AccountEnum.Client.CHANNEL})
public class ChannelController {

    private final ChannelService biAppService;

    /**
     * 渠道商 HOME 总览
     *
     * @return 渠道商首页总览(含钱包当前值, 采购金余额/商品席位)
     */
    @PostMapping("/home")
    public PlatformResult<HomeOverviewRes> home() {
        return PlatformResult.success(biAppService.channelHome());
    }

    /**
     * 渠道商本周交易走势
     *
     * @return 逐日交易走势项列表(周一为第 1 项)
     */
    @PostMapping("/weekTrend")
    public PlatformResult<List<TradeTrendItemRes>> weekTrend() {
        return PlatformResult.success(biAppService.channelWeekTrend());
    }

    /**
     * 渠道商本月交易走势
     *
     * @return 逐日交易走势项列表
     */
    @PostMapping("/monthTrend")
    public PlatformResult<List<TradeTrendItemRes>> monthTrend() {
        return PlatformResult.success(biAppService.channelMonthTrend());
    }

    /**
     * 渠道商待处理订单
     *
     * @return 待发货与售后待处理数量
     */
    @PostMapping("/orderTodo")
    public PlatformResult<ChannelOrderTodoRes> orderTodo() {
        return PlatformResult.success(biAppService.channelOrderTodo());
    }

}
