package com.newzkl.platform.plugin.appmarket.action.task;

import com.newzkl.platform.plugin.appmarket.domain.adapt.repository.AppMarketRewardPlanRepository;
import com.newzkl.platform.plugin.appmarket.domain.service.AppMarketRewardIssueDomain;
import com.newzkl.platform.plugin.appmarket.model.dto.AppMarketRewardPlanDTO;
import com.newzkl.platform.plugin.appmarket.model.enums.AppMarketEnum;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.mockito.junit.jupiter.MockitoSettings;
import org.mockito.quality.Strictness;

import java.time.LocalDateTime;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

/**
 * 奖励发放兜底任务测试
 *
 * <p>覆盖到期扫描、单行失败不阻塞、未到期不处理</p>
 *
 * @author noah
 */
@ExtendWith(MockitoExtension.class)
@MockitoSettings(strictness = Strictness.LENIENT)
@DisplayName("奖励发放兜底任务")
class AppMarketRewardIssueTaskTest {

    @Mock
    private AppMarketRewardPlanRepository appMarketRewardPlanRepository;
    @Mock
    private AppMarketRewardIssueDomain appMarketRewardIssueDomain;

    @InjectMocks
    private AppMarketRewardIssueTask appMarketRewardIssueTask;

    @Test
    @DisplayName("已到期计划逐笔发放, 单行失败不阻塞")
    void issue_duePlans_isolatesFailure() {
        AppMarketRewardPlanDTO failed = plan(91L);
        AppMarketRewardPlanDTO ok = plan(92L);
        when(appMarketRewardPlanRepository.listDue(any(LocalDateTime.class), eq(200)))
                .thenReturn(List.of(failed, ok));
        when(appMarketRewardIssueDomain.issue(failed)).thenThrow(new IllegalStateException("钱包不可用"));
        when(appMarketRewardIssueDomain.issue(ok)).thenReturn(true);

        assertDoesNotThrow(() -> appMarketRewardIssueTask.issue());

        verify(appMarketRewardIssueDomain).issue(failed);
        verify(appMarketRewardIssueDomain).issue(ok);
    }

    @Test
    @DisplayName("无到期计划: 不触发放发")
    void issue_noDuePlans_noIssue() {
        when(appMarketRewardPlanRepository.listDue(any(LocalDateTime.class), eq(200))).thenReturn(List.of());

        appMarketRewardIssueTask.issue();

        verify(appMarketRewardIssueDomain, never()).issue(any());
    }

    private AppMarketRewardPlanDTO plan(Long id) {
        AppMarketRewardPlanDTO plan = new AppMarketRewardPlanDTO();
        plan.setId(id);
        plan.setRewardKind(AppMarketEnum.RewardKind.JINDOU);
        plan.setStatus(AppMarketEnum.PlanStatus.PENDING_ISSUE);
        plan.setRecordNo("AMR-7001-" + id);
        return plan;
    }
}
