package com.newzkl.platform.plugin.activity.model.dto;

import com.newzkl.platform.base.biz.order.model.enums.OrderTypeEnum;
import com.newzkl.platform.base.common.core.model.money.Money;
import com.newzkl.platform.base.common.ddd.model.enums.market.CciActivityEnum;
import lombok.Data;

import java.io.Serializable;

/**
 * CCI 分佣订单基础信息领域对象
 *
 * <p>订单域出站端口回传的分佣所需最小订单字段, 分佣编排按此追代与计算</p>
 *
 * @author noah
 */
@Data
public class CciCommissionOrderDTO implements Serializable {

    /**
     * 订单ID
     * @ext 关联分佣记录的订单主键
     */
    private Long orderId;

    /**
     * 交易单号
     * @ext 分佣记录幂等键与入账流水 bizNo 前缀
     */
    private String orderNo;

    /**
     * 报单人账号ID
     * @ext 分佣追代起点 (generation 0 = 报单人本人)
     */
    private Long reporterAccountId;

    /**
     * 订单应付金额
     * @ext 分佣基数, 含三方 + CCI + 余额实付
     */
    private Money payAmount;

    /**
     * 余额支付金额
     * @ext 组合支付时余额科目实付, 支付事件绑定快照落关联表
     */
    private Money balancePayAmount;

    /**
     * CCI 支付金额
     * @ext 组合支付时 CCI 科目实付, 支付事件绑定快照落关联表
     */
    private Money cciPayAmount;

    /**
     * 扩展列1 订单类别
     * @ext 订单表 ext_column1 泛化扩展列透传, 1=普通订单, 2=CCI活动订单
     *      (字典权威 biz-order {@link OrderTypeEnum}); 活动订单判定以此为准
     */
    private Integer extColumn1;

    /**
     * CCI 分销活动ID
     * @ext 读订单 ext_column2 (泛化扩展列, 活动ID唯一真源), 普通单为 null
     */
    private Long activityId;

    /**
     * CCI 分销活动结算节点
     * @ext 下单时自活动快照落库, 分佣在订单到达该节点时触发; 存量为 null, 读侧按 PAY_FINISH 兜底
     */
    private CciActivityEnum.SettleNode settleNode;

    /**
     * 订单商品金额
     * @ext 月度账单项目月营收口径, 支付事件绑定快照落关联表
     */
    private Money goodsAmount;

    /**
     * 商品 SPU 编号
     * @ext 月度账单结算商品数去重口径, 支付事件绑定快照落关联表
     */
    private Long spuId;
}
