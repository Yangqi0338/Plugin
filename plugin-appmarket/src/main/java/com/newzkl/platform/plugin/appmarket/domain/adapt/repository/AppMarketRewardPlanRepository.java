package com.newzkl.platform.plugin.appmarket.domain.adapt.repository;

import com.newzkl.platform.base.common.core.model.money.Money;
import com.newzkl.platform.base.common.ddd.model.enums.market.FissionEnum;
import com.newzkl.platform.plugin.appmarket.model.dto.AppMarketRewardPlanDTO;
import com.newzkl.platform.plugin.appmarket.model.enums.AppMarketEnum;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;

/**
 * 应用市场奖励发放计划仓储
 *
 * @author noah
 */
public interface AppMarketRewardPlanRepository {

    /**
     * 批量新增发放计划
     *
     * @param plans 计划列表
     * @return 插入行数
     */
    int saveBatch(List<AppMarketRewardPlanDTO> plans);

    /**
     * 查询订单下已到期且待发放的计划
     *
     * @param orderId 订单主键
     * @param now 当前时间
     * @return 到期计划列表, 按到期时间升序; 无则空列表
     */
    List<AppMarketRewardPlanDTO> listDueByOrderId(Long orderId, LocalDateTime now);

    /**
     * 查询全部已到期且待发放的计划
     *
     * @param now 当前时间
     * @param limit 最大返回条数
     * @return 到期计划列表, 按到期时间升序; 无则空列表
     */
    List<AppMarketRewardPlanDTO> listDue(LocalDateTime now, int limit);

    /**
     * 条件置为已发放
     *
     * @param id 计划主键
     * @param issuedTime 实际发放时间
     * @return 本次推进成功返回 true, 已是已发放返回 false
     */
    boolean markIssued(Long id, LocalDateTime issuedTime);

    /**
     * 回写 CCI 换算结果
     *
     * @param id 计划主键
     * @param quantity 换算数量
     * @param unitPrice 换算单价
     * @return 影响行数
     */
    int updateCciResult(Long id, Money quantity, BigDecimal unitPrice);

    /**
     * 查询同一计划键下笔次更大的最近一条计划
     *
     * @param plan 当前计划
     * @return 下一笔计划, 无后续笔次返回 null
     */
    AppMarketRewardPlanDTO getNextPlan(AppMarketRewardPlanDTO plan);

    /**
     * 回写到期时间
     *
     * @param id 计划主键
     * @param dueTime 到期时间
     * @return 影响行数
     */
    int updateDueTime(Long id, LocalDateTime dueTime);

    /**
     * 汇总待发放奖励计划金额 (全平台)
     *
     * @param rewardKind 奖励类型
     * @return 待发放 installment_amount 合计, 无记录返回 0
     */
    Money sumPendingInstallment(AppMarketEnum.RewardKind rewardKind);

    /**
     * 按受益人账号汇总待发放奖励计划金额
     *
     * @param rewardKind 奖励类型
     * @param accountIds 受益人账号ID集合
     * @return 账号ID → 待发放金额合计, 无记录返回空映射
     */
    java.util.Map<Long, Money> sumPendingInstallmentByAccounts(
            AppMarketEnum.RewardKind rewardKind, List<Long> accountIds);

    /**
     * 按受益人账号汇总已发放奖励计划金额
     *
     * @param rewardKind 奖励类型
     * @param accountIds 受益人账号ID集合
     * @return 账号ID → 已发放金额合计, 无记录返回空映射
     */
    java.util.Map<Long, Money> sumIssuedInstallmentByAccounts(
            AppMarketEnum.RewardKind rewardKind, List<Long> accountIds);
}
