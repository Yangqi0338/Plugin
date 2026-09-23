package com.newzkl.platform.plugin.bi.model.res.admin;

import com.newzkl.platform.base.common.core.model.money.Money;
import lombok.Data;

import java.io.Serializable;

/**
 * 首页工作台 - 本月累计
 *
 * <p>本月累计: 实时表(今天) + 日表(本月 1 日至今)</p>
 */
@Data
public class MonthSummaryRes implements Serializable {

    /** 本月交易额
     * @ext 单位元; 出参序列化为元字符串
     */
    private Money monthGmv;

    /** 本月订单数(笔)
     */
    private Integer monthOrderCount;

    /** 本月退款金额
     * @ext 单位元
     */
    private Money monthRefundAmount;

    /** 本月新增会员(人)
     */
    private Integer monthMemberCount;

    /** 本月新入驻(户)
     */
    private Integer monthNewEnterCount;
}