package com.newzkl.platform.plugin.bi.infrastructure.entity.supplier;

import com.newzkl.platform.base.common.core.model.money.Money;
import com.newzkl.platform.plugin.bi.infrastructure.entity.BIBaseDO;
import lombok.Data;
import lombok.EqualsAndHashCode;

/** 供应商交易宽表业务字段 */
@EqualsAndHashCode(callSuper = true)
@Data
public abstract class TradeFieldsDO extends BIBaseDO {

    /** 供应商订单标识(当前模型取平台订单主键) */
    protected Long supplierOrderId;

    /** 渠道商ID(支付成功订单的分销来源) */
    protected Long channelId;

    /** 归属门店(支付/退款/发货明细的门店归属, 门店级查询按此过滤, 供应商级汇总不过滤) */
    protected Long storeId;

    /** 本次成交金额增量(供应商归属分摊金额) */
    protected Money payAmount;

    /** 本次成交订单数增量 */
    protected Integer payOrderCount;

    /** 本次供货订单数增量(全部发货完成) */
    protected Integer supplyOrderCount;

    /** 本次退款金额增量 */
    protected Money refundAmount;

    /** 业务日 yyyy-MM-dd(查询按日分组维度) */
    protected String statDate;
}
