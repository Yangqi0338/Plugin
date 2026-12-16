package com.newzkl.platform.plugin.bi.domain.service.impl;

import cn.hutool.core.collection.CollUtil;
import com.newzkl.platform.base.common.core.model.money.Money;
import com.newzkl.platform.base.common.ddd.infrastructure.mybatis.model.BizCountMap;
import com.newzkl.platform.base.common.ddd.model.query.QuerySupport;
import com.newzkl.platform.plugin.bi.domain.adapt.api.MmtHomeCurrentValueApi;
import com.newzkl.platform.plugin.bi.domain.service.BiStatSumDomain;
import com.newzkl.platform.plugin.bi.domain.service.MmtHomeStatDomain;
import com.newzkl.platform.plugin.bi.domain.support.MmtHomeMetrics;
import com.newzkl.platform.plugin.bi.infrastructure.entity.admin.MonthSummaryDO;
import com.newzkl.platform.plugin.bi.infrastructure.entity.admin.OverviewDO;
import com.newzkl.platform.plugin.bi.model.dto.MmtHomeScope;
import com.newzkl.platform.plugin.bi.model.dto.MmtHomeWindow;
import com.newzkl.platform.plugin.bi.model.enums.BiEventType;
import com.newzkl.platform.plugin.bi.model.res.admin.MmtHomeOverviewRes;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.util.Map;

/**
 * MMT 首页经营数据统计领域实现
 */
@Service
@RequiredArgsConstructor
public class MmtHomeStatDomainImpl implements MmtHomeStatDomain {

    private final BiStatSumDomain statSumDomain;

    private final MmtHomeCurrentValueApi currentValueApi;

    @Override
    public MmtHomeOverviewRes overview(MmtHomeScope scope, MmtHomeWindow window) {
        MmtHomeOverviewRes res = new MmtHomeOverviewRes();
        res.setPeriod(window.getPeriod());
        res.setStartDate(window.getCurrentStartDate().toString());
        res.setEndDate(window.getCurrentEndDate().toString());
        res.setPreviousStartDate(window.getPreviousStartDate().toString());
        res.setPreviousEndDate(window.getPreviousEndDate().toString());
        if (scope == null || scope.isEmpty()) {
            fillZeroChangePercent(res);
            return res;
        }

        BizCountMap currentSubmitted = sumSubmitted(window.getCurrentStartTime(), window.getCurrentEndTime());
        BizCountMap previousSubmitted = sumSubmitted(window.getPreviousStartTime(), window.getPreviousEndTime());
        Money gmvCurrent = firstMoney(currentSubmitted, "gmv");
        Money gmvPrevious = firstMoney(previousSubmitted, "gmv");
        res.getGmv().setCurrent(gmvCurrent);
        res.getGmv().setPrevious(gmvPrevious);
        res.getGmv().setChangePercent(MmtHomeMetrics.changePercent(gmvCurrent, gmvPrevious));
        int orderCurrent = firstInt(currentSubmitted, "order_count");
        int orderPrevious = firstInt(previousSubmitted, "order_count");
        res.getOrderCount().setCurrent(orderCurrent);
        res.getOrderCount().setPrevious(orderPrevious);
        res.getOrderCount().setChangePercent(MmtHomeMetrics.changePercent(orderCurrent, orderPrevious));

        BizCountMap currentPay = sumPay(window.getCurrentStartTime(), window.getCurrentEndTime());
        BizCountMap previousPay = sumPay(window.getPreviousStartTime(), window.getPreviousEndTime());
        Money payCurrent = firstMoney(currentPay, "pay_amount");
        Money payPrevious = firstMoney(previousPay, "pay_amount");
        res.getPayAmount().setCurrent(payCurrent);
        res.getPayAmount().setPrevious(payPrevious);
        res.getPayAmount().setChangePercent(MmtHomeMetrics.changePercent(payCurrent, payPrevious));
        int payOrderCurrent = firstInt(currentPay, "order_count");
        int payOrderPrevious = firstInt(previousPay, "order_count");
        res.getPayOrderCount().setCurrent(payOrderCurrent);
        res.getPayOrderCount().setPrevious(payOrderPrevious);
        res.getPayOrderCount().setChangePercent(MmtHomeMetrics.changePercent(payOrderCurrent, payOrderPrevious));

        BizCountMap currentRefund = sumRefund(window.getCurrentStartTime(), window.getCurrentEndTime());
        BizCountMap previousRefund = sumRefund(window.getPreviousStartTime(), window.getPreviousEndTime());
        Money refundCurrent = firstMoney(currentRefund, "refund_amount");
        Money refundPrevious = firstMoney(previousRefund, "refund_amount");
        res.getRefundAmount().setCurrent(refundCurrent);
        res.getRefundAmount().setPrevious(refundPrevious);
        res.getRefundAmount().setChangePercent(MmtHomeMetrics.changePercent(refundCurrent, refundPrevious));
        int refundOrderCurrent = firstInt(currentRefund, "order_count");
        int refundOrderPrevious = firstInt(previousRefund, "order_count");
        res.getRefundOrderCount().setCurrent(refundOrderCurrent);
        res.getRefundOrderCount().setPrevious(refundOrderPrevious);
        res.getRefundOrderCount().setChangePercent(MmtHomeMetrics.changePercent(refundOrderCurrent, refundOrderPrevious));

        BizCountMap currentMember = sumMemberRegister(window.getCurrentStartTime(), window.getCurrentEndTime());
        BizCountMap previousMember = sumMemberRegister(window.getPreviousStartTime(), window.getPreviousEndTime());
        int memberCurrent = firstInt(currentMember, "member_count");
        int memberPrevious = firstInt(previousMember, "member_count");
        res.getNewMemberCount().setCurrent(memberCurrent);
        res.getNewMemberCount().setPrevious(memberPrevious);
        res.getNewMemberCount().setChangePercent(MmtHomeMetrics.changePercent(memberCurrent, memberPrevious));

        int currentStoreCount = currentValueApi.storeCount(scope);
        int previousStoreCount = sumPreviousStores(window.getPreviousEndDate());
        res.getStoreCount().setCurrent(currentStoreCount);
        res.getStoreCount().setPrevious(previousStoreCount);
        res.getStoreCount().setChangePercent(MmtHomeMetrics.changePercent(currentStoreCount, previousStoreCount));
        return res;
    }

    /**
     * 空范围按合法零业务返回，所有环比为 0.00
     *
     * @param res 经营数据响应
     */
    private void fillZeroChangePercent(MmtHomeOverviewRes res) {
        res.getGmv().setChangePercent(MmtHomeMetrics.changePercent(Money.ZERO, Money.ZERO));
        res.getOrderCount().setChangePercent(MmtHomeMetrics.changePercent(0, 0));
        res.getPayAmount().setChangePercent(MmtHomeMetrics.changePercent(Money.ZERO, Money.ZERO));
        res.getPayOrderCount().setChangePercent(MmtHomeMetrics.changePercent(0, 0));
        res.getRefundAmount().setChangePercent(MmtHomeMetrics.changePercent(Money.ZERO, Money.ZERO));
        res.getRefundOrderCount().setChangePercent(MmtHomeMetrics.changePercent(0, 0));
        res.getStoreCount().setChangePercent(MmtHomeMetrics.changePercent(0, 0));
        res.getNewMemberCount().setChangePercent(MmtHomeMetrics.changePercent(0, 0));
    }

    private int sumPreviousStores(LocalDate previousEndDate) {
        QuerySupport query = new QuerySupport();
        query.addField("COUNT(DISTINCT fact_id) AS store_count");
        BizCountMap map = statSumDomain.sumAcrossTablesByTime(OverviewDO.class,
                Map.of("event_type", BiEventType.STORE_ENTER.name()),
                null, previousEndDate.atTime(LocalTime.MAX), query);
        return firstInt(map, "store_count");
    }

    private BizCountMap sumSubmitted(LocalDateTime start, LocalDateTime end) {
        QuerySupport query = new QuerySupport();
        query.addSumField("gmv");
        query.addField("COUNT(DISTINCT fact_id) AS order_count");
        return statSumDomain.sumAcrossTablesByTime(OverviewDO.class,
                Map.of("event_type", BiEventType.ORDER_CREATE.name()), start, end, query);
    }

    private BizCountMap sumPay(LocalDateTime start, LocalDateTime end) {
        QuerySupport query = new QuerySupport();
        query.addSumField("pay_amount");
        query.addField("COUNT(DISTINCT fact_id) AS order_count");
        return statSumDomain.sumAcrossTablesByTime(OverviewDO.class,
                Map.of("event_type", BiEventType.ORDER_PAY.name()), start, end, query);
    }

    private BizCountMap sumRefund(LocalDateTime start, LocalDateTime end) {
        QuerySupport query = new QuerySupport();
        query.addSumField("refund_amount");
        query.addField("COUNT(DISTINCT original_order_id) AS order_count");
        return statSumDomain.sumAcrossTablesByTime(MonthSummaryDO.class,
                Map.of("event_type", BiEventType.ORDER_REFUND.name(), "member_order", true), start, end, query);
    }

    private BizCountMap sumMemberRegister(LocalDateTime start, LocalDateTime end) {
        QuerySupport query = new QuerySupport();
        query.addField("COUNT(DISTINCT fact_id) AS member_count");
        return statSumDomain.sumAcrossTablesByTime(OverviewDO.class,
                Map.of("event_type", BiEventType.MEMBER_REGISTER.name()), start, end, query);
    }

    private Money firstMoney(BizCountMap map, String key) {
        if (CollUtil.isEmpty(map)) {
            return Money.ZERO;
        }
        return MmtHomeMetrics.moneyOf(map.getFirst().get(key));
    }

    private int firstInt(BizCountMap map, String key) {
        if (CollUtil.isEmpty(map)) {
            return 0;
        }
        return MmtHomeMetrics.intOf(map.getFirst().get(key));
    }
}
