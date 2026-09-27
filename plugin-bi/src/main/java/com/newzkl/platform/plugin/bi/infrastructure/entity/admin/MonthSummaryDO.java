package com.newzkl.platform.plugin.bi.infrastructure.entity.admin;

import com.newzkl.platform.base.common.core.model.money.Money;
import com.newzkl.platform.base.common.ddd.model.enums.account.AccountEnum;
import com.newzkl.platform.plugin.bi.model.annotation.BITableName;
import com.newzkl.platform.plugin.bi.infrastructure.entity.BIBaseDO;
import lombok.Data;
import lombok.EqualsAndHashCode;

/**
 * 首页·本月累计宽表(一个查询对应一个宽表)
 *
 * <p>字段 = 本月累计查询展示字段, 事件落库时累加。
 * 实时表: dws_realtime_admin_month_summary(今日, 无 bizDate)
 * 日表:   dws_day_admin_month_summary(T+1, 含 bizDate, 供本月累计)</p>
 */
@EqualsAndHashCode(callSuper = true)
@Data
@BITableName(client = AccountEnum.Client.ADMIN)
public class MonthSummaryDO extends BIBaseDO {

    /** 本月交易额
     * @ext 订单支付时 +amount; 落库 BIGINT(分)
     */
    private Money gmv;

    /** 本月订单数(笔)
     * @ext 订单支付时 +1
     */
    private Integer orderCount;

    /** 本月退款金额
     * @ext 退款通过时 +refundAmount; 落库 BIGINT(分)
     */
    private Money refundAmount;

    /** 本月新增会员(人)
     * @ext 会员注册时 +1
     */
    private Integer memberCount;

    /** 本月新入驻(户)
     * @ext 门店/商户入驻时 +1
     */
    private Integer newEnterCount;

}