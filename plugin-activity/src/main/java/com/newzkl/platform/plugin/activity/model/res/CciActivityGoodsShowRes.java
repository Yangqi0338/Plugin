package com.newzkl.platform.plugin.activity.model.res;

import com.newzkl.platform.base.common.core.model.money.Money;
import lombok.Data;
import lombok.EqualsAndHashCode;

/**
 * C 端活动商品展示行出参
 *
 * <p>活动专区商品卡, 在选择行基础上追加 CCI 与佣金角标金额, 按第一代 (下单人自返) 奖励配置计算</p>
 *
 * @author noah
 */
@Data
@EqualsAndHashCode(callSuper = true)
public class CciActivityGoodsShowRes extends CciActivityGoodsSelectRes {

    /**
     * CCI 奖励个数
     * @ext 第一代奖励配置的固定 cciAmount, 不随商品金额浮动, 与下单发放口径一致
     */
    private Money cciAmount;

    /**
     * 佣金金额
     * @ext 商品销售价 × 第一代奖励配置佣金比例 / 100, 与余额发放口径一致
     */
    private Money commissionAmount;

    /**
     * 当前用户是否买过该活动商品
     * @ext 按当前登录会员支付过的订单判定 (退款不回退), 未登录恒 false
     */
    private Boolean purchased;
}
