package com.newzkl.platform.plugin.activity.model.dto;

import com.newzkl.platform.base.common.core.model.money.Money;
import com.newzkl.platform.base.common.ddd.model.enums.market.CciActivityEnum;
import com.newzkl.platform.base.common.ddd.model.dto.BaseDTO;
import lombok.Data;
import lombok.EqualsAndHashCode;

import java.util.List;

/**
 * CCI 活动订单关联数据
 *
 * <p>原订单表上的活动快照列 (settle_node/refund_limit_list) 迁出后的载体, 并承接 CCI 订单的
 * 下单人与支付快照及分佣总额记录; 一行一订单, 幂等键 = orderId (唯一索引)</p>
 *
 * @author noah
 */
@Data
@EqualsAndHashCode(callSuper = true)
public class CciActivityOrderRelationDTO extends BaseDTO {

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
     * 活动编号
     * @ext 支付事件绑定现查活动时冗余落表 (原订单 activity_no 列迁出), 追溯用
     */
    private String activityNo;

    /**
     * 订单号
     * @ext 支付事件绑定时冗余落表, 月账单订单明细展示用 (订单号真源在订单表)
     */
    private String orderNo;

    /**
     * 下单人账号ID
     * @ext 报单人, 分佣追代起点 (generation 0 受益人)
     */
    private Long reporterAccountId;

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
     * 组合支付总金额
     * @ext 订单应付总额快照 (三方 + CCI + 余额实付), 支付事件绑定时落表
     */
    private Money payAmount;

    /**
     * 余额支付金额
     * @ext 组合支付时余额科目实付快照, 默认 0
     */
    private Money balancePayAmount;

    /**
     * CCI 支付金额
     * @ext 组合支付时 CCI 科目实付快照, 默认 0 (实扣真源在订单表 cci_pay_amount)
     */
    private Money cciPayAmount;

    /**
     * 订单商品金额
     * @ext 月度账单项目月营收口径 (订单 goods_amount), 支付事件绑定时落表
     */
    private Money goodsAmount;

    /**
     * 商品 SPU 编号
     * @ext 月度账单结算商品数去重口径, 支付事件绑定时落表
     */
    private Long spuId;

    /**
     * 分佣余额总额
     * @ext 分佣发放后回填, 默认 0
     */
    private Money commissionBalanceTotal;

    /**
     * 分佣 CCI 总个数
     * @ext 分佣发放后回填, 默认 0
     */
    private Money commissionCciTotal;
}
