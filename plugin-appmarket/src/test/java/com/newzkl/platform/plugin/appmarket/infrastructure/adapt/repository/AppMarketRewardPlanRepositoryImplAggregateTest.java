package com.newzkl.platform.plugin.appmarket.infrastructure.adapt.repository;

import com.newzkl.platform.base.common.core.model.money.Money;
import com.newzkl.platform.plugin.appmarket.infrastructure.dao.AppMarketRewardPlanDAO;
import com.newzkl.platform.plugin.appmarket.model.enums.AppMarketEnum;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.math.BigDecimal;
import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
@DisplayName("奖励计划聚合仓储")
class AppMarketRewardPlanRepositoryImplAggregateTest {

    @Mock
    private AppMarketRewardPlanDAO dao;

    @Test
    @DisplayName("待发放按状态/奖励类型汇总并转 Money")
    void sumPendingInstallment() {
        when(dao.selectMaps(any())).thenReturn(List.of(Map.of("amount", new BigDecimal("12345"))));
        AppMarketRewardPlanRepositoryImpl repository = new AppMarketRewardPlanRepositoryImpl(dao);

        Money result = repository.sumPendingInstallment(AppMarketEnum.RewardKind.JINDOU);

        assertEquals(12345L, result.getCent());
        ArgumentCaptor<com.baomidou.mybatisplus.core.conditions.query.QueryWrapper> captor =
                ArgumentCaptor.forClass(com.baomidou.mybatisplus.core.conditions.query.QueryWrapper.class);
        verify(dao).selectMaps(captor.capture());
        String sql = captor.getValue().getSqlSegment();
        assertTrue(sql.contains("reward_kind"));
        assertTrue(sql.contains("status"));
        assertTrue(sql.contains("del_flag"));
    }

    @Test
    @DisplayName("已发放按账号分组汇总")
    void sumIssuedByAccounts() {
        when(dao.selectMaps(any())).thenReturn(List.of(
                Map.of("benefit_account_id", 1L, "amount", new BigDecimal("500")),
                Map.of("benefit_account_id", 2L, "amount", new BigDecimal("300"))));
        AppMarketRewardPlanRepositoryImpl repository = new AppMarketRewardPlanRepositoryImpl(dao);

        Map<Long, Money> result = repository.sumIssuedInstallmentByAccounts(
                AppMarketEnum.RewardKind.CCI, List.of(1L, 2L));

        assertEquals(500L, result.get(1L).getCent());
        assertEquals(300L, result.get(2L).getCent());
    }

    @Test
    @DisplayName("待发放按账号分组汇总")
    void sumPendingByAccounts() {
        when(dao.selectMaps(any())).thenReturn(List.of(
                Map.of("benefit_account_id", 1L, "amount", new BigDecimal("700"))));
        AppMarketRewardPlanRepositoryImpl repository = new AppMarketRewardPlanRepositoryImpl(dao);

        Map<Long, Money> result = repository.sumPendingInstallmentByAccounts(
                AppMarketEnum.RewardKind.CCI, List.of(1L));

        assertEquals(700L, result.get(1L).getCent());
        ArgumentCaptor<com.baomidou.mybatisplus.core.conditions.query.QueryWrapper> captor =
                ArgumentCaptor.forClass(com.baomidou.mybatisplus.core.conditions.query.QueryWrapper.class);
        verify(dao).selectMaps(captor.capture());
        assertTrue(captor.getValue().getSqlSegment().contains("benefit_account_id"));
    }

    @Test
    @DisplayName("空账号集合不查询数据库")
    void emptyAccountsReturnsEmpty() {
        AppMarketRewardPlanRepositoryImpl repository = new AppMarketRewardPlanRepositoryImpl(dao);

        assertEquals(Map.of(), repository.sumIssuedInstallmentByAccounts(
                AppMarketEnum.RewardKind.JINDOU, List.of()));
        assertEquals(Map.of(), repository.sumPendingInstallmentByAccounts(
                AppMarketEnum.RewardKind.JINDOU, List.of()));
    }
}
