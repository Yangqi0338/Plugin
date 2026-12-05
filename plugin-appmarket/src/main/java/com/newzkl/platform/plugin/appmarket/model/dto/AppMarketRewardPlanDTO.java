package com.newzkl.platform.plugin.appmarket.model.dto;

import com.newzkl.platform.base.common.core.model.money.Money;
import com.newzkl.platform.base.common.ddd.model.enums.market.FissionEnum;
import com.newzkl.platform.plugin.appmarket.model.enums.AppMarketEnum;
import lombok.Data;

import java.math.BigDecimal;
import java.time.LocalDateTime;

/**
 * 应用市场奖励发放计划
 *
 * <p>粒度订单 × 应用 × 作用域 × 角色 × 奖励类型 × 笔次, 生成后按快照执行</p>
 *
 * @author noah
 */
@Data
public class AppMarketRewardPlanDTO {

    /**
     * 主键ID
     */
    private Long id;

    /**
     * 订单主键
     */
    private Long orderId;

    /**
     * 交易单号
     */
    private String orderNo;

    /**
     * 应用ID
     */
    private Long appId;

    /**
     * 奖励作用域
     */
    private AppMarketEnum.RewardScopeType scopeType;

    /**
     * 受益人角色
     */
    private FissionEnum.Role role;

    /**
     * 发放奖励类型
     */
    private AppMarketEnum.RewardKind rewardKind;

    /**
     * 笔次
     * @ext 金豆固定为 1, CCI 按规则模板从 1 起
     */
    private Integer seq;

    /**
     * 奖励基数
     * @ext 作用域内命中行货款合计
     */
    private Money baseAmount;

    /**
     * 奖励总额
     * @ext 基数 × 角色比例, 拆笔前金额
     */
    private Money totalAmount;

    /**
     * 本笔金额
     */
    private Money installmentAmount;

    /**
     * 本笔比例
     * @ext 金豆固定 100, CCI 取规则模板该笔比例
     */
    private BigDecimal installmentRatio;

    /**
     * 受益人账号
     */
    private Long benefitAccountId;

    /**
     * 幂等记录号
     * @ext 计划唯一, 同时用作换算与钱包入账业务单号
     */
    private String recordNo;

    /**
     * 计划状态
     */
    private AppMarketEnum.PlanStatus status;

    /**
     * 到期时间
     * @ext 首笔为结算时点, 后续笔由上一笔发放成功后推算
     */
    private LocalDateTime dueTime;

    /**
     * 实际发放时间
     */
    private LocalDateTime issuedTime;

    /**
     * CCI 换算数量
     * @ext 换算后落库, 重试复用; 非 CCI 计划为空
     */
    private Money cciQuantity;

    /**
     * CCI 换算单价
     * @ext 元/CCI, 8 位小数
     */
    private BigDecimal cciUnitPrice;

    /**
     * 规则模板快照
     * @ext 生成计划时固化, 后续模板调整不影响
     */
    private AppMarketRewardRuleTemplateConfig ruleSnapshot;
}
