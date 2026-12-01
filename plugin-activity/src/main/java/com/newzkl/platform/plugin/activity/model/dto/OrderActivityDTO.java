package com.newzkl.platform.plugin.activity.model.dto;

import com.newzkl.platform.base.common.core.model.money.Money;
import com.newzkl.platform.base.common.ddd.model.enums.market.CciActivityEnum;
import com.newzkl.platform.base.common.ddd.model.dto.BaseDTO;
import lombok.Data;
import lombok.EqualsAndHashCode;

import java.util.List;

/**
 * 活动订单关联数据
 *
 * <p>原订单表上的活动快照列 (settle_node/refund_limit_list/cci_pay_amount) 迁出后的载体,
 * 一行一订单, 幂等键 = orderId (唯一索引)</p>
 *
 * @author noah
 */
@Data
@EqualsAndHashCode(callSuper = true)
public class OrderActivityDTO extends BaseDTO {

    /**
     * 订单ID
     * @ext order 主键, 关联表按此与订单关联
     */
    private Long orderId;

    /**
     * 活动ID
     */
    private Long activityId;

    /**
     * 结算节点
     * @ext 分佣触发节点快照, 到达对应节点时发放分佣
     */
    private CciActivityEnum.SettleNode settleNode;

    /**
     * 售后限制项集合
     * @ext 活动售后限制勾选项快照, 取消/售后拦截按此判断
     */
    private List<CciActivityEnum.RefundFlag> refundLimitList;

    /**
     * CCI 实扣金额
     * @ext 组合支付时 CCI 科目实扣部分, 退款按此限额
     */
    private Money cciPayAmount;
}
