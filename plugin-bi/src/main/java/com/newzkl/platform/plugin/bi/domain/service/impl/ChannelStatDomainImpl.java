package com.newzkl.platform.plugin.bi.domain.service.impl;

import cn.hutool.core.collection.CollUtil;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.newzkl.platform.base.common.ddd.infrastructure.mybatis.model.BizCountMap;
import com.newzkl.platform.plugin.bi.domain.adapt.repository.StatRealtimeRepository;
import com.newzkl.platform.plugin.bi.domain.service.BiStatSumDomain;
import com.newzkl.platform.plugin.bi.domain.service.ChannelStatDomain;
import com.newzkl.platform.plugin.bi.infrastructure.entity.channel.ChannelHomeDO;
import com.newzkl.platform.plugin.bi.infrastructure.entity.channel.ChannelWeekTradeDO;
import com.newzkl.platform.plugin.bi.model.enums.BiStatRange;
import com.newzkl.platform.plugin.bi.model.query.ChannelHomeQuery;
import com.newzkl.platform.plugin.bi.model.res.channel.HomeOverviewRes;
import com.newzkl.platform.plugin.bi.model.res.channel.WeekTradeItemRes;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import java.util.ArrayList;
import java.util.List;

/**
 * 渠道商侧(channel)统计领域服务
 *
 * <p>按 client 维度划分: 本类只负责 {@code channel} 端宽表的维度查询。
 * 时间口径统一走 {@link BiStatSumDomain}: 实时宽表只留当天, 历史在日表。</p>
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class ChannelStatDomainImpl implements ChannelStatDomain {

    private final BiStatSumDomain statSumDomain;
    private final StatRealtimeRepository realtimeRepo;

    /**
     * 渠道商 HOME 总览
     *
     * <p>宽表行是增量 delta, 必须按当前渠道商账号隔离: 不加条件会把所有渠道商的增量加成一个数；
     * 账号缺失时返回空结果而非"全体之和", 避免多主体数据串号</p>
     *
     * <p>取值口径: 当前值类字段(总订单金额/订单数/采购金余额/商品席位)取 {@link BiStatRange#TOTAL}(实时+全量日表),
     * 今日(收益/支付金额/订单数)取 {@link BiStatRange#TODAY}(仅实时表), 昨日取昨天整天闭区间(历史在日表)</p>
     */
    @Override
    public HomeOverviewRes home(ChannelHomeQuery query) {
        Long channelId = query.getUserId();
        if (channelId == null) {
            log.warn("[BI][channel] HOME 查询缺少渠道商账号(userId), 拒绝跨主体聚合");
            return new HomeOverviewRes();
        }
        HomeOverviewRes res = new HomeOverviewRes();

        // 当前值类(总订单金额/订单数, 采购金/席位): 实时(今天) + 全量日表
        ChannelHomeQuery totalQuery = new ChannelHomeQuery();
        totalQuery.addSumField("order_amount", "order_count", "purchase_balance", "seat_total");
        BizCountMap totalMap = statSumDomain.sum(ChannelHomeDO.class, channelId, BiStatRange.TOTAL, totalQuery);
        if (totalMap != null) {
            ChannelHomeDO total = CollUtil.getFirst(totalMap.camelKeyCountMap().toList(ChannelHomeDO.class));
            if (total != null) {
                res.setTotalOrderAmount(total.getOrderAmount());
                res.setTotalOrderCount(total.getOrderCount());
                res.setPurchaseBalance(total.getPurchaseBalance());
                res.setSeatTotal(total.getSeatTotal());
            }
        }

        // 今日(收益/支付金额/订单数): 仅实时表
        ChannelHomeQuery todayQuery = new ChannelHomeQuery();
        todayQuery.addSumField("income", "pay_amount", "order_count");
        BizCountMap todayMap = statSumDomain.sum(ChannelHomeDO.class, channelId, BiStatRange.TODAY, todayQuery);
        if (todayMap != null) {
            ChannelHomeDO today = CollUtil.getFirst(todayMap.camelKeyCountMap().toList(ChannelHomeDO.class));
            if (today != null) {
                res.setTodayIncome(today.getIncome());
                res.setTodayPayAmount(today.getPayAmount());
                res.setTodayOrderCount(today.getOrderCount());
            }
        }

        // 昨日(收益/支付金额/订单数): BiStatRange.YESTERDAY = 仅日表 biz_date = 昨天
        ChannelHomeQuery yesterdayQuery = new ChannelHomeQuery();
        yesterdayQuery.addSumField("income", "pay_amount", "order_count");
        BizCountMap yesterdayMap = statSumDomain.sum(ChannelHomeDO.class, channelId, BiStatRange.YESTERDAY,
                yesterdayQuery);
        if (yesterdayMap != null) {
            ChannelHomeDO yesterdayDo = CollUtil.getFirst(yesterdayMap.camelKeyCountMap().toList(ChannelHomeDO.class));
            if (yesterdayDo != null) {
                res.setYesterdayIncome(yesterdayDo.getIncome());
                res.setYesterdayPayAmount(yesterdayDo.getPayAmount());
                res.setYesterdayOrderCount(yesterdayDo.getOrderCount());
            }
        }
        return res;
    }

    /** 渠道商本周交易走势(按星期) */
    @Override
    public List<WeekTradeItemRes> weekTrade(ChannelHomeQuery query) {
        query.addField("week_day");
        query.addSumField("amount");
        query.addGroupField("week_day");
        query.initSortField("week_day", false);
        BizCountMap countMap = realtimeRepo.sum(ChannelWeekTradeDO.class, new LambdaQueryWrapper<>(), query);
        List<WeekTradeItemRes> list = new ArrayList<>();
        if (countMap != null) {
            List<ChannelWeekTradeDO> rows = countMap.camelKeyCountMap().toList(ChannelWeekTradeDO.class);
            for (ChannelWeekTradeDO row : rows) {
                WeekTradeItemRes item = new WeekTradeItemRes();
                item.setWeekDay(row.getWeekDay());
                item.setAmount(row.getAmount());
                list.add(item);
            }
        }
        return list;
    }
}