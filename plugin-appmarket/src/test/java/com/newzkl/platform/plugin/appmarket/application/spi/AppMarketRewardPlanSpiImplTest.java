package com.newzkl.platform.plugin.appmarket.application.spi;

import com.newzkl.platform.base.common.core.model.exception.BusinessException;
import com.newzkl.platform.base.common.core.model.money.Money;
import com.newzkl.platform.base.common.ddd.model.enums.finance.PurseEnum;
import com.newzkl.platform.plugin.appmarket.domain.adapt.repository.AppMarketRewardPlanRepository;
import com.newzkl.platform.plugin.appmarket.model.enums.AppMarketEnum;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
@DisplayName("应用市场奖励计划 SPI")
class AppMarketRewardPlanSpiImplTest {

    @Mock
    private AppMarketRewardPlanRepository repository;

    @Test
    @DisplayName("余额映射 JINDOU, CCI币映射 CCI")
    void mapsPurseToRewardKind() {
        when(repository.sumPendingInstallment(AppMarketEnum.RewardKind.JINDOU)).thenReturn(Money.of("100"));
        when(repository.sumPendingInstallment(AppMarketEnum.RewardKind.CCI)).thenReturn(Money.of("60"));
        when(repository.sumIssuedInstallmentByAccounts(AppMarketEnum.RewardKind.JINDOU, List.of(1L, 2L)))
                .thenReturn(Map.of(1L, Money.of("20")));
        when(repository.sumPendingInstallmentByAccounts(AppMarketEnum.RewardKind.JINDOU, List.of(1L, 2L)))
                .thenReturn(Map.of(2L, Money.of("15")));
        AppMarketRewardPlanSpiImpl spi = new AppMarketRewardPlanSpiImpl(repository);

        assertEquals(100.0, spi.sumPendingInstallment(PurseEnum.Type.BALANCE).getAmount().doubleValue());
        assertEquals(60.0, spi.sumPendingInstallment(PurseEnum.Type.CCI_COIN).getAmount().doubleValue());
        Map<Long, Money> issued = spi.sumIssuedInstallmentByAccounts(
                PurseEnum.Type.BALANCE, List.of(1L, 2L, 1L));
        assertEquals(20.0, issued.get(1L).getAmount().doubleValue());
        Map<Long, Money> pending = spi.sumPendingInstallmentByAccounts(
                PurseEnum.Type.BALANCE, List.of(1L, 2L, 1L));
        assertEquals(15.0, pending.get(2L).getAmount().doubleValue());
        verify(repository).sumIssuedInstallmentByAccounts(AppMarketEnum.RewardKind.JINDOU, List.of(1L, 2L));
        verify(repository).sumPendingInstallmentByAccounts(AppMarketEnum.RewardKind.JINDOU, List.of(1L, 2L));
    }

    @Test
    @DisplayName("空账号不查询已发放, 待发放 null 返回 0")
    void emptyAccountsAndNullPending() {
        when(repository.sumPendingInstallment(AppMarketEnum.RewardKind.CCI)).thenReturn(null);
        AppMarketRewardPlanSpiImpl spi = new AppMarketRewardPlanSpiImpl(repository);

        assertEquals(0L, spi.sumPendingInstallment(PurseEnum.Type.CCI_COIN).getCent());
        assertEquals(Map.of(), spi.sumIssuedInstallmentByAccounts(PurseEnum.Type.CCI_COIN, List.of()));
        assertEquals(Map.of(), spi.sumPendingInstallmentByAccounts(PurseEnum.Type.CCI_COIN, List.of()));
    }

    @Test
    @DisplayName("非余额/CCI币科目拒绝")
    void rejectsUnsupportedPurse() {
        AppMarketRewardPlanSpiImpl spi = new AppMarketRewardPlanSpiImpl(repository);

        assertThrows(BusinessException.class, () -> spi.sumPendingInstallment(PurseEnum.Type.CCI));
        assertThrows(BusinessException.class, () -> spi.sumPendingInstallment(PurseEnum.Type.PURCHASE));
    }
}
