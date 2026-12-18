package com.newzkl.platform.plugin.activity.model.res;

import com.newzkl.platform.base.common.core.model.money.Money;
import lombok.Data;

import java.math.BigDecimal;

/**
 * CCI 月账单结算弹窗出参
 *
 * <p>结算确认弹窗回显数据: 分红比例取当前配置实时值 (展示用), 预结算分红/项目月营收
 * 取账单行快照; 确认结算按账单 dividendRatio 快照口径计算, 不随弹窗回显值漂移</p>
 *
 * @author noah
 */
@Data
public class CciBillSettleInfoRes {

    /**
     * 结算周期
     * @ext 格式 yyyy-MM (如 2026-11)
     */
    private String billMonth;

    /**
     * 分红比例 (当前配置)
     * @ext 字典实时值 (百分数), 仅弹窗展示; 结算计算按账单行回填的快照比例
     */
    private BigDecimal dividendRatio;

    /**
     * 项目月营收
     * @ext 账单行快照, 结算周期内订单商品金额合计
     */
    private Money projectRevenue;

    /**
     * 预结算分红
     * @ext 账单行快照 = 项目月营收 × 快照分红比例, 月度任务回填
     */
    private Money preSettleDividend;
}
