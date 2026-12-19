package com.newzkl.platform.plugin.appmarket.infrastructure.adapt.repository;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.conditions.query.QueryWrapper;
import com.baomidou.mybatisplus.core.conditions.update.LambdaUpdateWrapper;
import com.newzkl.platform.base.common.core.model.money.Money;
import com.newzkl.platform.base.common.core.mybatis.support.RepositorySupport;
import com.newzkl.platform.base.common.core.utils.common.TransferUtils;
import com.newzkl.platform.plugin.appmarket.domain.adapt.repository.AppMarketRewardPlanRepository;
import com.newzkl.platform.plugin.appmarket.infrastructure.dao.AppMarketRewardPlanDAO;
import com.newzkl.platform.plugin.appmarket.infrastructure.entity.AppMarketRewardPlanDO;
import com.newzkl.platform.plugin.appmarket.model.dto.AppMarketRewardPlanDTO;
import com.newzkl.platform.plugin.appmarket.model.enums.AppMarketEnum;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Repository;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * 应用市场奖励发放计划仓储实现
 *
 * @author noah
 */
@Repository
@RequiredArgsConstructor
public class AppMarketRewardPlanRepositoryImpl extends RepositorySupport implements AppMarketRewardPlanRepository {

    private final AppMarketRewardPlanDAO appMarketRewardPlanDAO;

    /**
     * 批量新增发放计划
     *
     * @param plans 计划列表
     * @return 插入行数
     */
    @Override
    public int saveBatch(List<AppMarketRewardPlanDTO> plans) {
        int count = 0;
        for (AppMarketRewardPlanDTO plan : plans) {
            count += appMarketRewardPlanDAO.insert(TransferUtils.transfer(plan, AppMarketRewardPlanDO.class));
        }
        return count;
    }

    /**
     * 查询订单下已到期且待发放的计划
     *
     * @param orderId 订单主键
     * @param now 当前时间
     * @return 到期计划列表, 按到期时间升序; 无则空列表
     */
    @Override
    public List<AppMarketRewardPlanDTO> listDueByOrderId(Long orderId, LocalDateTime now) {
        List<AppMarketRewardPlanDO> rows = appMarketRewardPlanDAO.selectList(new LambdaQueryWrapper<AppMarketRewardPlanDO>()
                .eq(AppMarketRewardPlanDO::getOrderId, orderId)
                .eq(AppMarketRewardPlanDO::getStatus, AppMarketEnum.PlanStatus.PENDING_ISSUE)
                .le(AppMarketRewardPlanDO::getDueTime, now)
                .orderByAsc(AppMarketRewardPlanDO::getDueTime)
                .orderByAsc(AppMarketRewardPlanDO::getId));
        return TransferUtils.transfers(rows, AppMarketRewardPlanDTO.class);
    }

    /**
     * 查询全部已到期且待发放的计划
     *
     * @param now 当前时间
     * @param limit 最大返回条数
     * @return 到期计划列表, 按到期时间升序; 无则空列表
     */
    @Override
    public List<AppMarketRewardPlanDTO> listDue(LocalDateTime now, int limit) {
        List<AppMarketRewardPlanDO> rows = appMarketRewardPlanDAO.selectList(new LambdaQueryWrapper<AppMarketRewardPlanDO>()
                .eq(AppMarketRewardPlanDO::getStatus, AppMarketEnum.PlanStatus.PENDING_ISSUE)
                .le(AppMarketRewardPlanDO::getDueTime, now)
                .orderByAsc(AppMarketRewardPlanDO::getDueTime)
                .orderByAsc(AppMarketRewardPlanDO::getId)
                .last("LIMIT " + limit));
        return TransferUtils.transfers(rows, AppMarketRewardPlanDTO.class);
    }

    /**
     * 条件置为已发放
     *
     * @param id 计划主键
     * @param issuedTime 实际发放时间
     * @return 本次推进成功返回 true, 已是已发放返回 false
     */
    @Override
    public boolean markIssued(Long id, LocalDateTime issuedTime) {
        int updated = appMarketRewardPlanDAO.update(null, new LambdaUpdateWrapper<AppMarketRewardPlanDO>()
                .eq(AppMarketRewardPlanDO::getId, id)
                .eq(AppMarketRewardPlanDO::getStatus, AppMarketEnum.PlanStatus.PENDING_ISSUE)
                .set(AppMarketRewardPlanDO::getStatus, AppMarketEnum.PlanStatus.ISSUED)
                .set(AppMarketRewardPlanDO::getIssuedTime, issuedTime));
        return updated > 0;
    }

    /**
     * 回写 CCI 换算结果
     *
     * @param id 计划主键
     * @param quantity 换算数量
     * @param unitPrice 换算单价
     * @return 影响行数
     */
    @Override
    public int updateCciResult(Long id, Money quantity, BigDecimal unitPrice) {
        return appMarketRewardPlanDAO.update(null, new LambdaUpdateWrapper<AppMarketRewardPlanDO>()
                .eq(AppMarketRewardPlanDO::getId, id)
                .set(AppMarketRewardPlanDO::getCciQuantity, quantity)
                .set(AppMarketRewardPlanDO::getCciUnitPrice, unitPrice));
    }

    /**
     * 查询同一计划键下笔次更大的最近一条计划
     *
     * @param plan 当前计划
     * @return 下一笔计划, 无后续笔次返回 null
     */
    @Override
    public AppMarketRewardPlanDTO getNextPlan(AppMarketRewardPlanDTO plan) {
        AppMarketRewardPlanDO next = appMarketRewardPlanDAO.selectOne(new LambdaQueryWrapper<AppMarketRewardPlanDO>()
                .eq(AppMarketRewardPlanDO::getOrderId, plan.getOrderId())
                .eq(AppMarketRewardPlanDO::getAppId, plan.getAppId())
                .eq(AppMarketRewardPlanDO::getScopeType, plan.getScopeType())
                .eq(AppMarketRewardPlanDO::getRole, plan.getRole())
                .eq(AppMarketRewardPlanDO::getRewardKind, plan.getRewardKind())
                .gt(AppMarketRewardPlanDO::getSeq, plan.getSeq())
                .orderByAsc(AppMarketRewardPlanDO::getSeq)
                .last("LIMIT 1"));
        return TransferUtils.transfer(next, AppMarketRewardPlanDTO.class);
    }

    /**
     * 回写到期时间
     *
     * @param id 计划主键
     * @param dueTime 到期时间
     * @return 影响行数
     */
    @Override
    public int updateDueTime(Long id, LocalDateTime dueTime) {
        return appMarketRewardPlanDAO.update(null, new LambdaUpdateWrapper<AppMarketRewardPlanDO>()
                .eq(AppMarketRewardPlanDO::getId, id)
                .set(AppMarketRewardPlanDO::getDueTime, dueTime));
    }

    @Override
    public Money sumPendingInstallment(AppMarketEnum.RewardKind rewardKind) {
        QueryWrapper<AppMarketRewardPlanDO> wrapper = new QueryWrapper<AppMarketRewardPlanDO>()
                .select("CAST(COALESCE(SUM(installment_amount), 0) AS SIGNED) AS amount")
                .eq("reward_kind", rewardKind.getCode())
                .eq("status", AppMarketEnum.PlanStatus.PENDING_ISSUE.getCode())
                .eq("del_flag", 0);
        List<Map<String, Object>> rows = appMarketRewardPlanDAO.selectMaps(wrapper);
        if (rows == null || rows.isEmpty()) {
            return Money.ZERO;
        }
        return Money.of(cents(rows.get(0).get("amount")));
    }

    @Override
    public Map<Long, Money> sumPendingInstallmentByAccounts(AppMarketEnum.RewardKind rewardKind,
                                                            List<Long> accountIds) {
        return sumInstallmentByAccounts(rewardKind, AppMarketEnum.PlanStatus.PENDING_ISSUE, accountIds);
    }

    @Override
    public Map<Long, Money> sumIssuedInstallmentByAccounts(AppMarketEnum.RewardKind rewardKind,
                                                           List<Long> accountIds) {
        return sumInstallmentByAccounts(rewardKind, AppMarketEnum.PlanStatus.ISSUED, accountIds);
    }

    private Map<Long, Money> sumInstallmentByAccounts(AppMarketEnum.RewardKind rewardKind,
                                                      AppMarketEnum.PlanStatus status, List<Long> accountIds) {
        if (accountIds == null || accountIds.isEmpty()) {
            return Map.of();
        }
        QueryWrapper<AppMarketRewardPlanDO> wrapper = new QueryWrapper<AppMarketRewardPlanDO>()
                .select("benefit_account_id", "CAST(COALESCE(SUM(installment_amount), 0) AS SIGNED) AS amount")
                .eq("reward_kind", rewardKind.getCode())
                .eq("status", status.getCode())
                .eq("del_flag", 0)
                .in("benefit_account_id", accountIds)
                .groupBy("benefit_account_id");
        List<Map<String, Object>> rows = appMarketRewardPlanDAO.selectMaps(wrapper);
        Map<Long, Money> result = new LinkedHashMap<>();
        if (rows == null) {
            return result;
        }
        for (Map<String, Object> row : rows) {
            Object accountId = row.get("benefit_account_id");
            if (accountId == null) {
                continue;
            }
            result.put(Long.valueOf(accountId.toString()), Money.of(cents(row.get("amount"))));
        }
        return result;
    }

    private long cents(Object value) {
        return value == null ? 0L : new BigDecimal(value.toString()).longValue();
    }
}
