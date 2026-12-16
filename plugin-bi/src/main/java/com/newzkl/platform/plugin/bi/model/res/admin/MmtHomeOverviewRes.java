package com.newzkl.platform.plugin.bi.model.res.admin;

import com.newzkl.platform.plugin.bi.model.enums.MmtHomePeriod;
import lombok.Data;

import java.io.Serializable;

/**
 * MMT 首页经营数据
 */
@Data
public class MmtHomeOverviewRes implements Serializable {

    /** 统计周期 */
    private MmtHomePeriod period;

    /** 本期开始日 */
    private String startDate;

    /** 本期结束日 */
    private String endDate;

    /** 上期开始日 */
    private String previousStartDate;

    /** 上期结束日 */
    private String previousEndDate;

    /** 交易额与订单数 */
    private MmtHomeMetricRes.MoneyMetric gmv = new MmtHomeMetricRes.MoneyMetric();

    /** 正式提交订单数 */
    private MmtHomeMetricRes.CountMetric orderCount = new MmtHomeMetricRes.CountMetric();

    /** 会员实付金额 */
    private MmtHomeMetricRes.MoneyMetric payAmount = new MmtHomeMetricRes.MoneyMetric();

    /** 会员支付订单数 */
    private MmtHomeMetricRes.CountMetric payOrderCount = new MmtHomeMetricRes.CountMetric();

    /** 会员退款金额 */
    private MmtHomeMetricRes.MoneyMetric refundAmount = new MmtHomeMetricRes.MoneyMetric();

    /** 退款订单数 */
    private MmtHomeMetricRes.CountMetric refundOrderCount = new MmtHomeMetricRes.CountMetric();

    /** 有效店铺数 */
    private MmtHomeMetricRes.CountMetric storeCount = new MmtHomeMetricRes.CountMetric();

    /** 新增会员数 */
    private MmtHomeMetricRes.CountMetric newMemberCount = new MmtHomeMetricRes.CountMetric();
}
