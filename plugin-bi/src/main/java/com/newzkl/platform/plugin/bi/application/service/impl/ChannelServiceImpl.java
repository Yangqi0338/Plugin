package com.newzkl.platform.plugin.bi.application.service.impl;

import com.newzkl.platform.base.common.core.redis.RedisEnum;
import com.newzkl.platform.base.common.ddd.model.auth.SecurityUtils;
import com.newzkl.platform.base.common.ddd.model.enums.finance.RefundEnum;
import com.newzkl.platform.base.common.ddd.model.enums.order.OrderEnum;
import com.newzkl.platform.plugin.bi.action.config.BiProperties;
import com.newzkl.platform.plugin.bi.application.service.ChannelService;
import com.newzkl.platform.plugin.bi.application.support.BiCache;
import com.newzkl.platform.plugin.bi.domain.adapt.api.ChannelOrderCountApi;
import com.newzkl.platform.plugin.bi.domain.adapt.api.ChannelWalletApi;
import com.newzkl.platform.plugin.bi.domain.service.ChannelStatDomain;
import com.newzkl.platform.plugin.bi.domain.service.GoodsSalesStatDomain;
import com.newzkl.platform.plugin.bi.model.dto.ChannelWalletInfo;
import com.newzkl.platform.plugin.bi.model.query.ChannelHomeQuery;
import com.newzkl.platform.plugin.bi.model.query.GoodsSalesQuery;
import com.newzkl.platform.plugin.bi.model.req.goods.GoodsSalesReq;
import com.newzkl.platform.plugin.bi.model.res.channel.ChannelOrderTodoRes;
import com.newzkl.platform.plugin.bi.model.res.channel.HomeOverviewRes;
import com.newzkl.platform.plugin.bi.model.res.channel.TradeTrendItemRes;
import com.newzkl.platform.plugin.bi.model.res.goods.GoodsSalesItemRes;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;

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

    private final ChannelStatDomain channelStatDomain;

    /** 渠道商钱包出站端口(基础层实现): 采购金余额/商品席位 */
    private final ChannelWalletApi channelWalletApi;

    /** 渠道商订单计数出站端口(基础层实现): 待发货/售后待处理 */
    private final ChannelOrderCountApi channelOrderCountApi;

    private final GoodsSalesStatDomain goodsSalesStatDomain;

    // ==================== 渠道商 HOME ====================

    @Override
    public HomeOverviewRes channelHome() {
        Long accountId = SecurityUtils.getAccountId();
        String key = RedisEnum.Key.BI_CHANNEL_HOME.getCode(accountId);
        return BiCache.getOrSet(key, BiProperties.overviewCacheTtl, () -> {
            ChannelHomeQuery query = new ChannelHomeQuery();
            query.setUserId(accountId);

            HomeOverviewRes res = channelStatDomain.home(query);

            // 采购金余额/商品席位 = 钱包当前值, 经钱包出站端口实时取(按当前登录身份)
            ChannelWalletInfo wallet = channelWalletApi.queryWallet(accountId, SecurityUtils.getIdentity());
            res.setPurchaseBalance(wallet.getPurchaseBalance());
            res.setSeatTotal(wallet.getSeatTotal());
            return res;
        });
    }

    /** 渠道商本周交易走势(按星期), 独立接口 */
    @Override
    public List<TradeTrendItemRes> channelWeekTrend() {
        Long accountId = SecurityUtils.getAccountId();
        String key = RedisEnum.Key.BI_CHANNEL_WEEK.getCode(accountId);
        return BiCache.getOrSet(key, BiProperties.overviewCacheTtl, () -> {
            ChannelHomeQuery query = new ChannelHomeQuery();
            query.setUserId(accountId);
            return channelStatDomain.weekTrend(query);
        });
    }

    /** 渠道商本月交易走势(逐日), 独立接口 */
    @Override
    public List<TradeTrendItemRes> channelMonthTrend() {
        Long accountId = SecurityUtils.getAccountId();
        String key = RedisEnum.Key.BI_CHANNEL_MONTH.getCode(accountId);
        return BiCache.getOrSet(key, BiProperties.overviewCacheTtl, () -> {
            ChannelHomeQuery query = new ChannelHomeQuery();
            query.setUserId(accountId);
            return channelStatDomain.monthTrend(query);
        });
    }

    /** 渠道商订单 TODO(待发货/售后待处理), 经订单计数出站端口组装(按当前登录账号) */
    @Override
    public ChannelOrderTodoRes channelOrderTodo() {
        Long accountId = SecurityUtils.getAccountId();
        ChannelOrderTodoRes res = new ChannelOrderTodoRes();
        // 待发货 = 订单状态 WAIT_DELIVERY 数量
        res.setShipPendingCount(channelOrderCountApi.countOrderByState(accountId, List.of(OrderEnum.State.WAIT_DELIVERY))
                .getOrDefault(OrderEnum.State.WAIT_DELIVERY, 0L).intValue());
        // 售后待处理 = 待渠道商审核(CHANNEL_WAIT)售后单数量
        res.setAfterSalePendingCount(channelOrderCountApi.countRefundByState(accountId, List.of(RefundEnum.State.CHANNEL_WAIT))
                .getOrDefault(RefundEnum.State.CHANNEL_WAIT, 0L).intValue());
        return res;
    }

    // ==================== 渠道商商品销售 ====================

    /** 渠道商铺货商品销量; 数据实时变化, 不做整方法缓存 */
    @Override
    public List<GoodsSalesItemRes> channelGoodsSales(GoodsSalesReq req) {
        Long accountId = SecurityUtils.getAccountId();
        if (accountId == null) {
            log.warn("[BI][channel] 铺货商品销量查询缺少登录账号, 拒绝跨渠道商聚合");
            return new ArrayList<>();
        }
        // 数据隔离: 维度过滤按当前登录渠道商账号注入(不接受请求传入)
        return goodsSalesStatDomain.goodsSales(GoodsSalesQuery.of(req, Map.<String, Object>of("channel_id", accountId)));
    }

    /** 渠道商选品商品销量: 与平台商品中心同口径(全局), 故不加维度过滤 */
    @Override
    public List<GoodsSalesItemRes> channelSelectionGoodsSales(GoodsSalesReq req) {
        return goodsSalesStatDomain.goodsSales(GoodsSalesQuery.of(req, null));
    }
}
