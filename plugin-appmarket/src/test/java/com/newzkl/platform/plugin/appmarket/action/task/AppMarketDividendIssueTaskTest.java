package com.newzkl.platform.plugin.appmarket.action.task;

import com.newzkl.platform.plugin.appmarket.domain.adapt.repository.AppMarketDividendBillRepository;
import com.newzkl.platform.plugin.appmarket.domain.service.AppMarketDividendDomain;
import com.newzkl.platform.plugin.appmarket.model.dto.AppMarketDividendBillDTO;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.mockito.junit.jupiter.MockitoSettings;
import org.mockito.quality.Strictness;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

/**
 * 分红发放兜底任务测试
 *
 * <p>覆盖续发扫描与单账单失败隔离</p>
 *
 * @author noah
 */
@ExtendWith(MockitoExtension.class)
@MockitoSettings(strictness = Strictness.LENIENT)
@DisplayName("分红发放兜底任务")
class AppMarketDividendIssueTaskTest {

    @Mock
    private AppMarketDividendBillRepository appMarketDividendBillRepository;
    @Mock
    private AppMarketDividendDomain appMarketDividendDomain;

    @InjectMocks
    private AppMarketDividendIssueTask appMarketDividendIssueTask;

    @Test
    @DisplayName("已发起未完成账单逐单续发, 单账单失败不阻塞")
    void issue_resumesBills_isolatesFailure() {
        AppMarketDividendBillDTO failed = bill(11L);
        AppMarketDividendBillDTO ok = bill(12L);
        when(appMarketDividendBillRepository.listSettleResume(200)).thenReturn(List.of(failed, ok));
        doThrow(new IllegalStateException("换算不可用")).when(appMarketDividendDomain).settle(11L, null);

        assertDoesNotThrow(() -> appMarketDividendIssueTask.issue());

        verify(appMarketDividendDomain).settle(11L, null);
        verify(appMarketDividendDomain).settle(12L, null);
    }

    @Test
    @DisplayName("无待续发账单: 不触发结算")
    void issue_noBills_noSettle() {
        when(appMarketDividendBillRepository.listSettleResume(200)).thenReturn(List.of());

        appMarketDividendIssueTask.issue();

        verify(appMarketDividendDomain, never()).settle(anyLong(), any());
    }

    private AppMarketDividendBillDTO bill(Long id) {
        AppMarketDividendBillDTO bill = new AppMarketDividendBillDTO();
        bill.setId(id);
        return bill;
    }
}
