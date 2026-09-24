package com.newzkl.platform.plugin.bi.model.event;

import com.newzkl.platform.base.common.core.model.money.Money;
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

    /** 结算单据标识(该笔分润来源的结算单, 供明细追溯)
     * @ext 早期生产方消息无此字段, 反序列化为 null
     */
    private Long settleOrderNo;

    /** 分润金额(结算入账额)
     * @ext 生产方负载为元数值, 反序列化按元解读
     */
    private Money amount;

    /** 业务真实发生时间(分润入账时刻, 由生产方携带) */
    private LocalDateTime occurredAt;
}