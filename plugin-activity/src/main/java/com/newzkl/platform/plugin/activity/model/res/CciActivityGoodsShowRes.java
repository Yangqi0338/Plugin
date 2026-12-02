package com.newzkl.platform.plugin.activity.model.res;

import com.newzkl.platform.base.common.core.model.money.Money;
import lombok.Data;
import lombok.EqualsAndHashCode;

/**
 * C 端活动商品展示行出参
 *
 * <p>活动专区商品卡, 在选择行基础上追加 CCI 与佣金角标金额, 按当前用户是否买过该活动商品切换奖励配置:
 * 未买过 (含未登录) 按自返 (generation 0) 配置, 买过按直推 (generation 1) 配置, 无对应配置显示 0</p>
 *
 * @author noah
 */
@Data
@EqualsAndHashCode(callSuper = true)
public class CciActivityGoodsShowRes extends CciActivityGoodsSelectRes {

    /**
     * CCI 奖励个数
     * @ext 已购切换后代际奖励配置的固定 cciAmount, 不随商品金额浮动, 与下单发放口径一致; 无对应配置为 0
     */
    private Money cciAmount;

    /**
     * 佣金金额
     * @ext 商品销售价 × 已购切换后代际奖励配置佣金比例 / 100, 与余额发放口径一致; 无对应配置为 0
     */
    private Money commissionAmount;
}
