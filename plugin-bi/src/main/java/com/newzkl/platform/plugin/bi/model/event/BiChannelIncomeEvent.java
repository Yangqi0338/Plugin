package com.newzkl.platform.plugin.bi.model.event;

import com.newzkl.platform.base.common.core.model.money.Money;
import com.newzkl.platform.base.common.ddd.model.enums.order.OrderEnum;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.io.Serializable;
import java.time.LocalDateTime;

/**
 * 渠道商结算分润收益事件
 * @ext 仅渠道商结算分润(FINANCE_CHANNEL_INCOME); 增量累计今日/昨日收益
 */
@Data
@AllArgsConstructor
@NoArgsConstructor
public class BiChannelIncomeEvent implements Serializable {

    /** 归属渠道商账号 */
    private Long accountId;

    /** 订单主键(数值型事实单据主键, 供明细追溯)
     * @ext 早期生产方消息无此字段, 反序列化为 null
     */
    private Long orderId;

    /** 结算单据标识(该笔分润来源的订单号, 供日志追溯) */
    private String settleOrderNo;

    /** 分润金额(结算入账额)
     * @ext 按元解读
     */
    private Money amount;

    /** 订单类型，用于区分会员订单与渠道商采购单 */
    private OrderEnum.OrderType orderType;

    /** 业务真实发生时间(分润入账时刻, 由生产方携带) */
    private LocalDateTime occurredAt;
}
