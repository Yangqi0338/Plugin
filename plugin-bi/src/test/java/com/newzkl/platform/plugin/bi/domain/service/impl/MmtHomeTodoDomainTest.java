package com.newzkl.platform.plugin.bi.domain.service.impl;

import com.newzkl.platform.plugin.bi.domain.adapt.api.MmtHomeCurrentValueApi;
import com.newzkl.platform.plugin.bi.model.res.admin.MmtHomeTodoRes;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.time.LocalDateTime;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class MmtHomeTodoDomainTest {

    @Mock
    private MmtHomeCurrentValueApi currentValueApi;

    @Test
    void assemblesSixTodoCountsAndFixesUnconnectedMetricsToZero() {
        LocalDateTime now = LocalDateTime.of(2026, 12, 16, 10, 0);
        when(currentValueApi.waitDeliveryOrderCount()).thenReturn(2);
        when(currentValueApi.overdueOrderCount(now)).thenReturn(3);
        when(currentValueApi.refundingOrderCount()).thenReturn(4);
        when(currentValueApi.soldOutGoodsCount()).thenReturn(5);

        MmtHomeTodoRes res = new MmtHomeTodoDomainImpl(currentValueApi).todo(now);

        assertEquals(2, res.getWaitDeliveryCount());
        assertEquals(3, res.getOverdueCount());
        assertEquals(4, res.getRefundingOrderCount());
        assertEquals(5, res.getSoldOutCount());
        assertEquals(0, res.getPendingViolationCount());
        assertEquals(0, res.getPendingEntryAuditCount());
        verify(currentValueApi).waitDeliveryOrderCount();
        verify(currentValueApi).overdueOrderCount(now);
        verify(currentValueApi).refundingOrderCount();
        verify(currentValueApi).soldOutGoodsCount();
    }

    @Test
    void returnsAllZeroWhenNoTodoData() {
        LocalDateTime now = LocalDateTime.of(2026, 12, 16, 10, 0);

        MmtHomeTodoRes res = new MmtHomeTodoDomainImpl(currentValueApi).todo(now);

        assertEquals(0, res.getWaitDeliveryCount());
        assertEquals(0, res.getOverdueCount());
        assertEquals(0, res.getRefundingOrderCount());
        assertEquals(0, res.getSoldOutCount());
        assertEquals(0, res.getPendingViolationCount());
        assertEquals(0, res.getPendingEntryAuditCount());
        verify(currentValueApi).waitDeliveryOrderCount();
        verify(currentValueApi).overdueOrderCount(now);
        verify(currentValueApi).refundingOrderCount();
        verify(currentValueApi).soldOutGoodsCount();
    }
}
