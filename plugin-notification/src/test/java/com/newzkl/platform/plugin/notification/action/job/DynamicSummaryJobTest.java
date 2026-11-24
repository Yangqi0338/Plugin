package com.newzkl.platform.plugin.notification.action.job;

import com.newzkl.platform.plugin.notification.domain.service.DynamicDomain;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.time.LocalDate;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.Mockito.verify;

/**
 * {@link DynamicSummaryJob} 汇总调度测试
 *
 * @author noah
 */
@DisplayName("动态单日汇总 Job")
@ExtendWith(MockitoExtension.class)
class DynamicSummaryJobTest {

    @Mock
    private DynamicDomain dynamicDomain;

    @InjectMocks
    private DynamicSummaryJob job;

    @Test
    @DisplayName("单次触发补偿昨日尾巴并聚合今日, 共聚合两天")
    void summarizeYesterdayAndToday() {
        job.marqueeDynamicSummary();

        ArgumentCaptor<LocalDate> captor = ArgumentCaptor.forClass(LocalDate.class);
        verify(dynamicDomain, org.mockito.Mockito.times(2)).summarize(captor.capture());
        List<LocalDate> dates = captor.getAllValues();
        LocalDate today = LocalDate.now();
        assertEquals(List.of(today.minusDays(1), today), dates);
    }
}
