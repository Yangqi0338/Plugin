package com.newzkl.platform.plugin.activity.domain.service.impl;

import com.newzkl.platform.plugin.activity.domain.adapt.repository.CciCommissionRecordRepository;
import com.newzkl.platform.plugin.activity.model.dto.CciCommissionEnteredSumDTO;
import com.newzkl.platform.base.common.core.model.exception.BusinessException;
import com.newzkl.platform.base.common.core.model.money.Money;
import com.newzkl.platform.base.common.ddd.model.enums.finance.PurseEnum;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

/**
 * CCI 分佣已入账按账号分组汇总测试
 *
 * <p>覆盖钱包「平台钱包用户列表」累计结算金额口径: 科目白名单拒绝、空账号集短路、
 * 余额/CCI 科目分发; Money 无自定义 equals, 金额断言用 same() 或 getAmount().doubleValue()</p>
 */
@ExtendWith(MockitoExtension.class)
class CciCommissionDomainImplEnteredSumTest {

    @Mock
    private CciCommissionRecordRepository cciCommissionRecordRepository;

    @InjectMocks
    private CciCommissionDomainImpl cciCommissionDomain;

    @Test
    @DisplayName("余额科目: 分发到 balance_amount 分组汇总")
    void balanceTypeDispatchesToBalanceSum() {
        CciCommissionEnteredSumDTO row = new CciCommissionEnteredSumDTO();
        row.setAccountId(100L);
        Money amount = Money.of("10.00");
        row.setAmount(amount);
        when(cciCommissionRecordRepository.listEnteredCommissionBalance(List.of(100L)))
                .thenReturn(List.of(row));

        List<CciCommissionEnteredSumDTO> result = cciCommissionDomain.listEnteredCommission(
                PurseEnum.Type.BALANCE, List.of(100L));

        assertEquals(1, result.size());
        assertEquals(100L, result.get(0).getAccountId());
        assertEquals(10.0, result.get(0).getAmount().getAmount().doubleValue());
        verify(cciCommissionRecordRepository, never()).listEnteredCommissionCci(List.of(100L));
    }

    @Test
    @DisplayName("CCI 科目: 分发到 cci_amount 分组汇总")
    void cciTypeDispatchesToCciSum() {
        when(cciCommissionRecordRepository.listEnteredCommissionCci(List.of(200L)))
                .thenReturn(List.of());

        List<CciCommissionEnteredSumDTO> result = cciCommissionDomain.listEnteredCommission(
                PurseEnum.Type.CCI, List.of(200L));

        assertTrue(result.isEmpty());
        verify(cciCommissionRecordRepository, never()).listEnteredCommissionBalance(List.of(200L));
    }

    @Test
    @DisplayName("空账号集: 短路返回空集, 不触发仓储查询")
    void emptyAccountIdsShortCircuits() {
        List<CciCommissionEnteredSumDTO> result = cciCommissionDomain.listEnteredCommission(
                PurseEnum.Type.BALANCE, List.of());

        assertTrue(result.isEmpty());
        verify(cciCommissionRecordRepository, never()).listEnteredCommissionBalance(List.of());
    }

    @Test
    @DisplayName("其他科目拒绝: 仅开放余额/CCI, 其余抛参数异常")
    void otherPurseTypesShouldBeRejected() {
        BusinessException exception = assertThrows(BusinessException.class,
                () -> cciCommissionDomain.listEnteredCommission(PurseEnum.Type.PURCHASE, List.of(100L)));

        assertEquals("参数异常:钱包分佣分组汇总仅支持余额与CCI科目", exception.getMessage());
    }
}
