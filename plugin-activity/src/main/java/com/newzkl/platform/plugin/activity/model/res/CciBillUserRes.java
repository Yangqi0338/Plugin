package com.newzkl.platform.plugin.activity.model.res;

import com.newzkl.platform.base.common.core.model.money.Money;
import lombok.Data;

import java.math.BigDecimal;

/**
 * CCI 月账单人员明细出参
 *
 * <p>账单行展开的个人业绩与分红分摊, 用户信息 (昵称/头像) 经 biz-auth 端口按页补齐</p>
 *
 * @author noah
 */
@Data
public class CciBillUserRes {

    /**
     * 账号ID
     */
    private Long accountId;

    /**
     * 用户昵称
     * @ext 账号查不到时留空
     */
    private String nickname;

    /**
     * 用户头像
     * @ext 账号查不到时留空
     */
    private String head;

    /**
     * 个人业绩
     * @ext 结算周期内本人下单的订单商品金额合计
     */
    private Money personalAmount;

    /**
     * 直推业绩
     * @ext 结算周期内直接下级下单的订单商品金额合计
     */
    private Money directAmount;

    /**
     * 团队业绩
     * @ext = 个人业绩 + 直推业绩
     */
    private Money teamAmount;

    /**
     * 团队业绩占比
     * @ext 存小数原值 (如 0.4375), 前端 ×100 展示百分比
     */
    private BigDecimal teamRatio;

    /**
     * 预结算CCI
     * @ext = 项目月营收 × 分红比例 × 团队业绩占比
     */
    private Money preSettleCci;

    /**
     * 实际结算CCI
     * @ext 结算确认后回填, 未结算为 null
     */
    private Money actualSettleCci;
}
