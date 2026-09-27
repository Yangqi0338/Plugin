package com.newzkl.platform.plugin.bi.infrastructure.entity.fact;

import com.newzkl.platform.base.common.core.model.money.Money;
import com.newzkl.platform.base.common.core.mybatis.entity.BaseDO;
import com.newzkl.platform.base.common.ddd.model.enums.account.AccountEnum;
import com.newzkl.platform.plugin.bi.model.enums.BiEventType;
import lombok.Data;
import lombok.EqualsAndHashCode;

/**
 * 支付事件事实表(每事件一行)
 *
 * <p>支付中心支付总额/手续费/分账/对账差异 统计的数据源。</p>
 */
@EqualsAndHashCode(callSuper = true)
@Data
public class FactPaymentDO extends BaseDO {

    /** 支付单/分账单ID
     */
    private Long paymentId;

    /** 事件类型(支付/手续费/分账/对账)
     */
    private BiEventType eventType;

    /** 所属端
     */
    private AccountEnum.Client client;

    /** 关联订单
     */
    private Long orderId;

    /** 支付金额
     * @ext 落库 BIGINT(分)
     */
    private Money payAmount;

    /** 手续费
     * @ext 落库 BIGINT(分)
     */
    private Money feeAmount;
}
