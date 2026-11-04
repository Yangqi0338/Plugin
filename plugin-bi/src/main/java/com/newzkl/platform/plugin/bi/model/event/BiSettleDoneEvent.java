package com.newzkl.platform.plugin.bi.model.event;

import com.newzkl.platform.base.common.core.model.money.Money;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.io.Serializable;
import java.time.LocalDateTime;

/**
 * 结算完成事件(BI 侧镜像)
 *
 * <p>一行消息 = 一张结算单; 消费侧按单头总金额写一行结算宽表增量</p>
 */
@Data
@AllArgsConstructor
@NoArgsConstructor
public class BiSettleDoneEvent implements Serializable {

    /** 结算单主键 */
    private Long settleRecordId;

    /** 归属供应商账号 */
    private Long supplierId;

    /** 结算单应结毛额 */
    private Money settleAmount;

    /** 保证金抽成金额; 实际入账 = settleAmount - depositAmount */
    private Money depositAmount;

    /** 实际入账时间 */
    private LocalDateTime occurredAt;
}
