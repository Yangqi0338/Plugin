package com.newzkl.platform.plugin.appmarket.infrastructure.entity;

import com.baomidou.mybatisplus.annotation.TableName;
import com.newzkl.platform.base.common.core.model.money.Money;
import com.newzkl.platform.base.common.core.mybatis.entity.BaseDO;
import com.newzkl.platform.base.common.ddd.model.enums.market.FissionEnum;
import com.newzkl.platform.plugin.appmarket.model.dto.AppMarketRewardRuleTemplateConfig;
import com.newzkl.platform.plugin.appmarket.model.enums.AppMarketEnum;
import lombok.Data;
import lombok.EqualsAndHashCode;
import org.dromara.autotable.annotation.ColumnNotNull;
import org.dromara.autotable.annotation.ColumnType;
import org.dromara.autotable.annotation.TableIndex;
import org.dromara.autotable.annotation.TableIndexes;
import org.dromara.autotable.annotation.enums.IndexTypeEnum;
import org.dromara.autotable.annotation.mysql.MysqlTypeConstant;
import org.dromara.mpe.autofill.annotation.JsonSerializable;

import java.math.BigDecimal;
import java.time.LocalDateTime;

/**
 * 应用市场奖励发放计划
 *
 * <p>粒度订单 × 应用 × 作用域 × 角色 × 奖励类型 × 笔次; 唯一键承担结算重复事件幂等</p>
 *
 * @author noah
 */
@EqualsAndHashCode(callSuper = true)
@Data
@TableName(value = "appmarket_reward_plan", autoResultMap = true)
@TableIndexes({
        @TableIndex(name = "uk_plan", type = IndexTypeEnum.UNIQUE,
                fields = {"orderId", "appId", "scopeType", "role", "rewardKind", "seq", "delFlag"}),
        @TableIndex(name = "idx_status_due", fields = {"status", "dueTime"}),
        @TableIndex(name = "idx_order", fields = {"orderId"}),
        @TableIndex(name = "idx_benefit", fields = {"benefitAccountId"})
})
public class AppMarketRewardPlanDO extends BaseDO {

    /**
     * 订单主键
     */
    @ColumnNotNull
    private Long orderId;

    /**
     * 交易单号
     */
    @ColumnType(length = 32)
    private String orderNo;

    /**
     * 应用ID
     */
    @ColumnNotNull
    private Long appId;

    /**
     * 奖励作用域
     */
    @ColumnNotNull
    private AppMarketEnum.RewardScopeType scopeType;

    /**
     * 受益人角色
     */
    @ColumnNotNull
    private FissionEnum.Role role;

    /**
     * 发放奖励类型
     */
    @ColumnNotNull
    private AppMarketEnum.RewardKind rewardKind;

    /**
     * 笔次
     */
    @ColumnNotNull
    private Integer seq;

    /**
     * 奖励基数
     * @ext 作用域内命中行货款合计
     */
    @ColumnNotNull
    private Money baseAmount;

    /**
     * 奖励总额
     */
    @ColumnNotNull
    private Money totalAmount;

    /**
     * 本笔金额
     */
    @ColumnNotNull
    private Money installmentAmount;

    /**
     * 本笔比例
     * @ext 百分数
     */
    @ColumnType(value = MysqlTypeConstant.DECIMAL, length = 8, decimalLength = 2)
    private BigDecimal installmentRatio;

    /**
     * 受益人账号
     */
    @ColumnNotNull
    private Long benefitAccountId;

    /**
     * 幂等记录号
     * @ext 计划唯一, 同时用作换算与钱包入账业务单号
     */
    @ColumnNotNull
    @ColumnType(length = 128)
    private String recordNo;

    /**
     * 计划状态
     */
    @ColumnNotNull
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
     * @ext 分定点存储; 换算后落库, 重试复用
     */
    private Money cciQuantity;

    /**
     * CCI 换算单价
     * @ext 元/CCI, 8 位小数
     */
    @ColumnType(value = MysqlTypeConstant.DECIMAL, length = 24, decimalLength = 8)
    private BigDecimal cciUnitPrice;

    /**
     * 规则模板快照
     * @ext JSON 列, 生成计划时固化
     */
    @JsonSerializable
    private AppMarketRewardRuleTemplateConfig ruleSnapshot;
}
