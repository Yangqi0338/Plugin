package com.newzkl.platform.plugin.bi.infrastructure.entity.admin;

import com.newzkl.platform.base.common.core.model.money.Money;
import com.newzkl.platform.base.common.ddd.model.enums.account.AccountEnum;
import com.newzkl.platform.plugin.bi.model.annotation.BITableName;
import com.newzkl.platform.plugin.bi.infrastructure.entity.BIBaseDO;
import lombok.Data;
import lombok.EqualsAndHashCode;

/**
 * 首页·实时概况宽表(一个查询对应一个宽表)
 *
 * <p>字段 = 实时概况查询展示字段, 事件落库时累加。
 * 实时表: dws_realtime_admin_overview(今日, 无 bizDate)
 * 日表:   dws_day_admin_overview(T+1, 含 bizDate, 供昨日对比/本月累计)</p>
 */
@EqualsAndHashCode(callSuper = true)
@Data
@BITableName(client = AccountEnum.Client.ADMIN)
public class OverviewDO extends BIBaseDO {

    /** 交易额
     * @ext 下单时 +amount(下单订单总额); 落库 BIGINT(分)
     */
    private Money gmv;

    /** 支付金额
     * @ext 支付成功后 +amount; 落库 BIGINT(分)
     */
    private Money payAmount;

    /** 支付订单(笔)
     * @ext 订单支付时 +1
     */
    private Integer payOrderCount;

    /** 订单数(笔, 下单即 +1 仅增不减, 非已支付订单)
     * @ext 下单时 +1(筛分: 与支付订单 pay_order_count 区分)
     */
    private Integer orderCount;

    /** 新增会员(人)
     * @ext 会员注册时 +1
     */
    private Integer memberCount;

    /** 上链存证(条)
     * @ext 上链事件时 +1
     */
    private Integer evidenceCount;

    /** 新增商品数(笔, SPU 审核通过即 +1 仅增不减)
     * @ext 商品(SPU)审核通过时 +1
     */
    private Integer newGoodsCount;
    
}
