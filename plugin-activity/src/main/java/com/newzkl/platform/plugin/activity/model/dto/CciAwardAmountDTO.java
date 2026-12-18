package com.newzkl.platform.plugin.activity.model.dto;

import com.newzkl.platform.base.common.core.model.money.Money;
import lombok.Data;

import java.io.Serializable;

/**
 * CCI 活动第一代 (下单人自返) 奖励金额计算结果
 *
 * <p>C 端展示角标口径: CCI 为奖励个数, 佣金 (金豆余额) 为余额奖励金额</p>
 *
 * @author noah
 */
@Data
public class CciAwardAmountDTO implements Serializable {

    private static final long serialVersionUID = 1L;

    /**
     * CCI 奖励个数
     * @ext 第一代奖励配置的固定 cciAmount, 不随商品金额浮动, 与下单发放口径一致
     */
    private Money cciAmount;

    /**
     * 佣金金额 (金豆余额)
     * @ext 商品销售价 × 第一代奖励配置佣金比例 / 100, 与余额发放口径一致
     */
    private Money commissionAmount;
}
