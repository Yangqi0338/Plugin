package com.newzkl.platform.plugin.activity.model.event;

import com.newzkl.platform.base.common.core.model.money.Money;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.io.Serializable;
import java.time.LocalDateTime;

/**
 * 结算完成事件(市场域侧镜像)
 *
 * <p>镜像 biz-order 结算完成消息体, 事件为供应商月度聚合维度不含订单,
 * 订阅方按结算单主键反查订单后逐单触发分佣</p>
 *
 * @author noah
 */
@Data
@AllArgsConstructor
@NoArgsConstructor
public class CciSettleDoneEvent implements Serializable {

    /**
     * 结算单主键
     * @ext 反查归属订单主键集的依据
     */
    private Long settleRecordId;

    /**
     * 归属供应商账号
     * @ext 仅日志排查用, 分佣编排不依赖
     */
    private Long supplierId;

    /**
     * 结算单应结毛额
     */
    private Money settleAmount;

    /**
     * 保证金抽成金额
     * @ext 实际入账 = settleAmount - depositAmount
     */
    private Money depositAmount;

    /**
     * 实际入账时间
     */
    private LocalDateTime occurredAt;
}
