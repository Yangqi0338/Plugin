package com.newzkl.platform.plugin.bi.application.service.impl;

import com.newzkl.platform.base.biz.finance.facade.PurseFacade;
import com.newzkl.platform.base.biz.finance.facade.model.PurseBalanceRpcVO;
import com.newzkl.platform.base.biz.order.facade.OrderFacade;
import com.newzkl.platform.base.common.ddd.model.auth.SecurityUtils;
import com.newzkl.platform.base.common.ddd.model.enums.finance.PurseEnum;
import com.newzkl.platform.base.common.ddd.model.enums.finance.RefundEnum;
import com.newzkl.platform.base.common.ddd.model.enums.order.OrderEnum;
import com.newzkl.platform.plugin.bi.application.service.ChannelService;
import com.newzkl.platform.plugin.bi.domain.service.ChannelStatDomain;
import com.newzkl.platform.plugin.bi.model.query.ChannelHomeQuery;
import com.newzkl.platform.plugin.bi.model.res.channel.ChannelOrderTodoRes;
import com.newzkl.platform.plugin.bi.model.res.channel.HomeOverviewRes;
import com.newzkl.platform.plugin.bi.model.res.channel.TradeTrendItemRes;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import java.util.List;

/**
 * BI 应用编排服务
 *
 * <p>所有 BI 统计查询的编排入口, 组合 Domain 层 + 缓存 + 配置。
 * 按身份端路由: 平台/供应商/渠道商等。</p>
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class ChannelServiceImpl implements ChannelService {

    /** 进行中(待处理)售后状态集: 售后中的状态码 0..9(见 RefundEnum.State 注释) */
    private static final List<RefundEnum.State> ACTIVE_REFUND_STATES = List.of(
            RefundEnum.State.CHANNEL_WAIT,
            RefundEnum.State.SUPPLIER_WAIT,
            RefundEnum.State.FREIGHT_WAIT,
            RefundEnum.State.RECEIVE_WAIT,
            RefundEnum.State.PLATFORM_WAIT,
            RefundEnum.State.PLATFORM_ING,
            RefundEnum.State.MONEY_ING
    );
    
    private final ChannelStatDomain channelStatDomain;

    private final PurseFacade purseFacade;

    private final OrderFacade orderFacade;

    // ==================== 渠道商 HOME ====================

    @Override
    public HomeOverviewRes channelHome() {
        ChannelHomeQuery query = new ChannelHomeQuery();
        query.setUserId(SecurityUtils.getAccountId());

        HomeOverviewRes res = channelStatDomain.home(query);

        // 采购金余额(采购金钱包) / 商品席位(商品位钱包) 属钱包当前值, 经账户域 facade 实时取(按当前登录身份)
        List<PurseBalanceRpcVO> purses = purseFacade.queryAccountPurse(query.getUserId(), SecurityUtils.getIdentity(),
                List.of(PurseEnum.Type.PURCHASE, PurseEnum.Type.GOODS_SEAT));
        for (PurseBalanceRpcVO p : purses) {
            if (p.getPurseType() == PurseEnum.Type.PURCHASE && p.getAmount() != null) {
                res.setPurchaseBalance(p.getAmount().getAmount());
            } else if (p.getPurseType() == PurseEnum.Type.GOODS_SEAT && p.getTotalAmount() != null) {
                // 席位按分数值存储, total_amount(分)=席位累计数, 取 cent 还原
                res.setSeatTotal((int) p.getTotalAmount().getCent());
            }
        }
        return res;
    }

    /** 渠道商本周交易走势(按星期), 独立接口 */
    @Override
    public List<TradeTrendItemRes> channelWeekTrend() {
        ChannelHomeQuery query = new ChannelHomeQuery();
        query.setUserId(SecurityUtils.getAccountId());
        return channelStatDomain.weekTrend(query);
    }

    /** 渠道商本月交易走势(逐日), 独立接口 */
    @Override
    public List<TradeTrendItemRes> channelMonthTrend() {
        ChannelHomeQuery query = new ChannelHomeQuery();
        query.setUserId(SecurityUtils.getAccountId());
        return channelStatDomain.monthTrend(query);
    }

    /** 渠道商订单 TODO(待发货/售后待处理), 经订单域 facade 通用计数接口组装(按当前登录账号) */
    @Override
    public ChannelOrderTodoRes channelOrderTodo() {
        Long accountId = SecurityUtils.getAccountId();
        ChannelOrderTodoRes res = new ChannelOrderTodoRes();
        // 待发货 = 订单状态 WAIT_DELIVERY 数量
        res.setShipPendingCount(orderFacade.countOrderByState(accountId, List.of(OrderEnum.State.WAIT_DELIVERY))
                .getOrDefault(OrderEnum.State.WAIT_DELIVERY, 0L).intValue());
        // 售后待处理 = 进行中售后状态数量之和
        long afterSale = 0L;
        for (Long count : orderFacade.countRefundByState(accountId, ACTIVE_REFUND_STATES).values()) {
            afterSale += count;
        }
        res.setAfterSalePendingCount((int) afterSale);
        return res;
    }
}
