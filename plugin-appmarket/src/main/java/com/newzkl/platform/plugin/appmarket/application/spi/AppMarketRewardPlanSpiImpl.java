package com.newzkl.platform.plugin.appmarket.application.spi;

import cn.hutool.core.collection.CollUtil;
import com.newzkl.platform.base.biz.finance.domain.adapt.spi.AppMarketRewardPlanSpi;
import com.newzkl.platform.base.common.core.model.exception.BaseErrorCode;
import com.newzkl.platform.base.common.core.model.exception.ThrowsException;
import com.newzkl.platform.base.common.core.model.money.Money;
import com.newzkl.platform.base.common.ddd.model.enums.finance.PurseEnum;
import com.newzkl.platform.plugin.appmarket.domain.adapt.repository.AppMarketRewardPlanRepository;
import com.newzkl.platform.plugin.appmarket.model.enums.AppMarketEnum;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

import java.util.ArrayList;
import java.util.Collection;
import java.util.List;
import java.util.Map;

/**
 * 应用市场奖励计划查询 SPI 实现
 */
@Component
@RequiredArgsConstructor
public class AppMarketRewardPlanSpiImpl implements AppMarketRewardPlanSpi {

    private final AppMarketRewardPlanRepository appMarketRewardPlanRepository;

    @Override
    public Money sumPendingInstallment(PurseEnum.Type purseType) {
        AppMarketEnum.RewardKind rewardKind = resolveRewardKind(purseType);
        Money amount = appMarketRewardPlanRepository.sumPendingInstallment(rewardKind);
        return amount == null ? Money.ZERO : amount;
    }

    @Override
    public Map<Long, Money> sumPendingInstallmentByAccounts(PurseEnum.Type purseType,
                                                            Collection<Long> accountIds) {
        AppMarketEnum.RewardKind rewardKind = resolveRewardKind(purseType);
        List<Long> ids = normalizeAccountIds(accountIds);
        if (ids.isEmpty()) {
            return Map.of();
        }
        Map<Long, Money> result = appMarketRewardPlanRepository
                .sumPendingInstallmentByAccounts(rewardKind, ids);
        return result == null ? Map.of() : result;
    }

    @Override
    public Map<Long, Money> sumIssuedInstallmentByAccounts(PurseEnum.Type purseType,
                                                           Collection<Long> accountIds) {
        AppMarketEnum.RewardKind rewardKind = resolveRewardKind(purseType);
        List<Long> ids = normalizeAccountIds(accountIds);
        if (ids.isEmpty()) {
            return Map.of();
        }
        Map<Long, Money> result = appMarketRewardPlanRepository
                .sumIssuedInstallmentByAccounts(rewardKind, ids);
        return result == null ? Map.of() : result;
    }

    private List<Long> normalizeAccountIds(Collection<Long> accountIds) {
        if (CollUtil.isEmpty(accountIds)) {
            return List.of();
        }
        return accountIds.stream().filter(java.util.Objects::nonNull).distinct().toList();
    }

    private AppMarketEnum.RewardKind resolveRewardKind(PurseEnum.Type purseType) {
        ThrowsException.isTrue(purseType != PurseEnum.Type.BALANCE
                        && purseType != PurseEnum.Type.CCI_COIN,
                BaseErrorCode.PARAM, "奖励计划查询仅支持余额与CCI币科目");
        return purseType == PurseEnum.Type.BALANCE
                ? AppMarketEnum.RewardKind.JINDOU : AppMarketEnum.RewardKind.CCI;
    }
}
