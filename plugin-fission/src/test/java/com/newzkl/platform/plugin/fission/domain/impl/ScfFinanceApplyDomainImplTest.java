package com.newzkl.platform.plugin.fission.domain.impl;

import com.newzkl.platform.base.common.core.model.exception.BusinessException;
import com.newzkl.platform.base.common.ddd.model.enums.audit.AuditEnum;
import com.newzkl.platform.plugin.fission.domain.adapt.repository.ScfFinanceApplyRepository;
import com.newzkl.platform.plugin.fission.model.dto.ScfFinanceApply;
import com.newzkl.platform.plugin.fission.model.dto.ScfFinanceQuota;
import com.newzkl.platform.plugin.fission.model.enums.ScfFinanceTypeEnum;
import com.newzkl.platform.plugin.fission.model.res.ScfFinanceApplyStatusItem;
import com.newzkl.platform.plugin.fission.model.res.ScfFinanceApplyStatusRes;
import com.newzkl.platform.plugin.fission.model.res.ScfFinanceQuotaRes;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

/**
 * 供应链金融申请领域服务单元测试 (仓储端口 mock)
 *
 * @author noah
 */
@ExtendWith(MockitoExtension.class)
class ScfFinanceApplyDomainImplTest {

    @Mock
    private ScfFinanceApplyRepository scfFinanceApplyRepository;

    @InjectMocks
    private ScfFinanceApplyDomainImpl scfFinanceApplyDomain;

    private ScfFinanceApply apply(ScfFinanceTypeEnum financeType) {
        ScfFinanceApply apply = new ScfFinanceApply();
        apply.setFinanceType(financeType);
        apply.setAccountId(1L);
        apply.setApplyNo("SCF_FAKE");
        apply.setAuditState(AuditEnum.State.SUCCESS);
        apply.setApplyAmount(new BigDecimal("50"));
        return apply;
    }

    @Test
    void submit_blocksSameTypeAuditing() {
        when(scfFinanceApplyRepository.existsAuditing(ScfFinanceTypeEnum.ADVANCE_PURCHASE, 1L)).thenReturn(true);

        assertThatThrownBy(() -> scfFinanceApplyDomain.submitScfFinanceApply(apply(ScfFinanceTypeEnum.ADVANCE_PURCHASE)))
                .isInstanceOf(BusinessException.class);
        verify(scfFinanceApplyRepository, never()).applySave(any(ScfFinanceApply.class));
    }

    @Test
    void submit_allowsCrossTypeAuditing() {
        when(scfFinanceApplyRepository.existsAuditing(ScfFinanceTypeEnum.RECEIVABLE_FINANCING, 1L)).thenReturn(false);
        when(scfFinanceApplyRepository.applySave(any(ScfFinanceApply.class))).thenReturn(9L);

        Long id = scfFinanceApplyDomain.submitScfFinanceApply(apply(ScfFinanceTypeEnum.RECEIVABLE_FINANCING));

        assertThat(id).isEqualTo(9L);
    }

    @Test
    void submit_forcesAuditingAndClearsApplyNo() {
        when(scfFinanceApplyRepository.existsAuditing(ScfFinanceTypeEnum.ADVANCE_PURCHASE, 1L)).thenReturn(false);
        when(scfFinanceApplyRepository.applySave(any(ScfFinanceApply.class))).thenReturn(9L);

        scfFinanceApplyDomain.submitScfFinanceApply(apply(ScfFinanceTypeEnum.ADVANCE_PURCHASE));

        ArgumentCaptor<ScfFinanceApply> captor = ArgumentCaptor.forClass(ScfFinanceApply.class);
        verify(scfFinanceApplyRepository).applySave(captor.capture());
        assertThat(captor.getValue().getApplyNo()).isNull();
        assertThat(captor.getValue().getAuditState()).isEqualTo(AuditEnum.State.AUDITING);
    }

    @Test
    void pass_requiresAuditingState() {
        ScfFinanceApply current = new ScfFinanceApply();
        current.setId(5L);
        current.setAuditState(AuditEnum.State.FAIL);
        when(scfFinanceApplyRepository.apply(5L)).thenReturn(current);

        assertThatThrownBy(() -> scfFinanceApplyDomain.pass(5L)).isInstanceOf(BusinessException.class);
        verify(scfFinanceApplyRepository, never()).applyEdit(any(ScfFinanceApply.class));
    }

    @Test
    void pass_setsSuccess() {
        ScfFinanceApply current = new ScfFinanceApply();
        current.setId(5L);
        current.setAuditState(AuditEnum.State.AUDITING);
        when(scfFinanceApplyRepository.apply(5L)).thenReturn(current);

        scfFinanceApplyDomain.pass(5L);

        ArgumentCaptor<ScfFinanceApply> captor = ArgumentCaptor.forClass(ScfFinanceApply.class);
        verify(scfFinanceApplyRepository).applyEdit(captor.capture());
        assertThat(captor.getValue().getAuditState()).isEqualTo(AuditEnum.State.SUCCESS);
    }

    @Test
    void refuse_setsFailWithReason() {
        ScfFinanceApply current = new ScfFinanceApply();
        current.setId(5L);
        current.setAuditState(AuditEnum.State.AUDITING);
        when(scfFinanceApplyRepository.apply(5L)).thenReturn(current);

        scfFinanceApplyDomain.refuse(5L, "资料不全");

        ArgumentCaptor<ScfFinanceApply> captor = ArgumentCaptor.forClass(ScfFinanceApply.class);
        verify(scfFinanceApplyRepository).applyEdit(captor.capture());
        assertThat(captor.getValue().getAuditState()).isEqualTo(AuditEnum.State.FAIL);
        assertThat(captor.getValue().getAuditRefuseReason()).isEqualTo("资料不全");
    }

    @Test
    void detail_missingThrows() {
        when(scfFinanceApplyRepository.apply(404L)).thenReturn(null);

        assertThatThrownBy(() -> scfFinanceApplyDomain.scfFinanceApplyDetail(404L)).isInstanceOf(BusinessException.class);
    }

    @Test
    void quota_initializesBothTypesWhenMissing() {
        when(scfFinanceApplyRepository.quota(anyLong(), any(ScfFinanceTypeEnum.class))).thenReturn(null);

        scfFinanceApplyDomain.scfFinanceQuota(1L);

        ArgumentCaptor<ScfFinanceQuota> captor = ArgumentCaptor.forClass(ScfFinanceQuota.class);
        verify(scfFinanceApplyRepository, times(2)).quotaSave(captor.capture());
        List<ScfFinanceQuota> saved = captor.getAllValues();
        assertThat(saved).extracting(ScfFinanceQuota::getFinanceType)
                .containsExactlyInAnyOrder(ScfFinanceTypeEnum.ADVANCE_PURCHASE, ScfFinanceTypeEnum.RECEIVABLE_FINANCING);
        assertThat(saved).extracting(ScfFinanceQuota::getQuotaAmount)
                .allSatisfy(amount -> assertThat(amount).isBetween(30, 100));
    }

    @Test
    void quota_returnsFixedValuesWithoutSaving() {
        ScfFinanceQuota advance = new ScfFinanceQuota();
        advance.setQuotaAmount(50);
        ScfFinanceQuota receivable = new ScfFinanceQuota();
        receivable.setQuotaAmount(80);
        when(scfFinanceApplyRepository.quota(1L, ScfFinanceTypeEnum.ADVANCE_PURCHASE)).thenReturn(advance);
        when(scfFinanceApplyRepository.quota(1L, ScfFinanceTypeEnum.RECEIVABLE_FINANCING)).thenReturn(receivable);

        ScfFinanceQuotaRes res = scfFinanceApplyDomain.scfFinanceQuota(1L);

        assertThat(res.getAdvancePurchaseQuota()).isEqualTo(50);
        assertThat(res.getReceivableFinancingQuota()).isEqualTo(80);
        assertThat(res.getTotalQuota()).isEqualTo(130);
        verify(scfFinanceApplyRepository, never()).quotaSave(any(ScfFinanceQuota.class));
    }

    @Test
    void applyStatus_returnsLatestApplyPerType() {
        ScfFinanceApply advance = apply(ScfFinanceTypeEnum.ADVANCE_PURCHASE);
        advance.setCreateTime(LocalDateTime.of(2026, 11, 20, 10, 0));
        ScfFinanceApply receivable = apply(ScfFinanceTypeEnum.RECEIVABLE_FINANCING);
        receivable.setAuditState(AuditEnum.State.FAIL);
        receivable.setAuditRefuseReason("资料不全");
        when(scfFinanceApplyRepository.latestApply(1L, ScfFinanceTypeEnum.ADVANCE_PURCHASE)).thenReturn(advance);
        when(scfFinanceApplyRepository.latestApply(1L, ScfFinanceTypeEnum.RECEIVABLE_FINANCING)).thenReturn(receivable);

        ScfFinanceApplyStatusRes res = scfFinanceApplyDomain.scfFinanceApplyStatus(1L);

        assertThat(res.getApplyStatuses()).hasSize(2);
        assertThat(res.getApplyStatuses()).extracting(ScfFinanceApplyStatusItem::getFinanceType)
                .containsExactly(ScfFinanceTypeEnum.ADVANCE_PURCHASE, ScfFinanceTypeEnum.RECEIVABLE_FINANCING);
        assertThat(item(res, ScfFinanceTypeEnum.ADVANCE_PURCHASE).getAuditState()).isEqualTo(AuditEnum.State.SUCCESS);
        assertThat(item(res, ScfFinanceTypeEnum.RECEIVABLE_FINANCING).getAuditState()).isEqualTo(AuditEnum.State.FAIL);
        assertThat(item(res, ScfFinanceTypeEnum.RECEIVABLE_FINANCING).getRefuseReason()).isEqualTo("资料不全");
        assertThat(item(res, ScfFinanceTypeEnum.ADVANCE_PURCHASE).getApplyTime())
                .isEqualTo(LocalDateTime.of(2026, 11, 20, 10, 0));
    }

    @Test
    void applyStatus_neverAppliedTypeHasNullState() {
        when(scfFinanceApplyRepository.latestApply(1L, ScfFinanceTypeEnum.ADVANCE_PURCHASE)).thenReturn(null);
        when(scfFinanceApplyRepository.latestApply(1L, ScfFinanceTypeEnum.RECEIVABLE_FINANCING)).thenReturn(null);

        ScfFinanceApplyStatusRes res = scfFinanceApplyDomain.scfFinanceApplyStatus(1L);

        assertThat(res.getApplyStatuses()).hasSize(2);
        assertThat(res.getApplyStatuses()).allSatisfy(status -> {
            assertThat(status.getFinanceType()).isNotNull();
            assertThat(status.getAuditState()).isNull();
            assertThat(status.getRefuseReason()).isNull();
            assertThat(status.getApplyTime()).isNull();
        });
    }

    private ScfFinanceApplyStatusItem item(ScfFinanceApplyStatusRes res, ScfFinanceTypeEnum financeType) {
        return res.getApplyStatuses().stream()
                .filter(status -> status.getFinanceType() == financeType)
                .findFirst()
                .orElseThrow();
    }

    @Test
    void quota_initializesOnlyMissingType() {
        ScfFinanceQuota advance = new ScfFinanceQuota();
        advance.setQuotaAmount(50);
        when(scfFinanceApplyRepository.quota(1L, ScfFinanceTypeEnum.ADVANCE_PURCHASE)).thenReturn(advance);
        when(scfFinanceApplyRepository.quota(1L, ScfFinanceTypeEnum.RECEIVABLE_FINANCING)).thenReturn(null);

        ScfFinanceQuotaRes res = scfFinanceApplyDomain.scfFinanceQuota(1L);

        assertThat(res.getAdvancePurchaseQuota()).isEqualTo(50);
        assertThat(res.getReceivableFinancingQuota()).isBetween(30, 100);
        assertThat(res.getTotalQuota()).isEqualTo(50 + res.getReceivableFinancingQuota());
        verify(scfFinanceApplyRepository, times(1)).quotaSave(any(ScfFinanceQuota.class));
    }
}
