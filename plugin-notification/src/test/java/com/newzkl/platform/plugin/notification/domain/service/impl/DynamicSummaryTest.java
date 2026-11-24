package com.newzkl.platform.plugin.notification.domain.service.impl;

import com.newzkl.platform.plugin.notification.domain.adapt.repository.DynamicConfigRepository;
import com.newzkl.platform.plugin.notification.domain.adapt.repository.DynamicRepository;
import com.newzkl.platform.plugin.notification.infrastructure.entity.DynamicDO;
import com.newzkl.platform.plugin.notification.model.enums.DynamicEnum;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.time.LocalDate;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyCollection;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

/**
 * {@link DynamicDomainImpl#summarize} 单日汇总测试
 *
 * <p>统计类不再落隐藏原始行, 汇总 Job 直接对当日展示行按 statSource 口径聚合</p>
 *
 * @author noah
 */
@DisplayName("动态单日汇总")
@ExtendWith(MockitoExtension.class)
class DynamicSummaryTest {

    private static final LocalDate DATE = LocalDate.of(2026, 11, 23);

    private static final String EVENT_DATE = "2026-11-23";

    @Mock
    private DynamicRepository dynamicRepository;

    @Mock
    private DynamicConfigRepository dynamicConfigRepository;

    private DynamicDomainImpl domain;

    @BeforeEach
    void setUp() {
        domain = new DynamicDomainImpl(dynamicRepository, dynamicConfigRepository);
    }

    @Test
    @DisplayName("按展示行聚合各统计类型, 全过程不写隐藏原始行")
    void aggregatesVisibleRowsWithoutHiddenRows() {
        when(dynamicConfigRepository.isEnabled(any())).thenReturn(true);
        when(dynamicRepository.countVisibleRaw(eq(List.of(101)), eq(EVENT_DATE))).thenReturn(2L);
        when(dynamicRepository.countDistinctBizNo(eq(List.of(307, 310)), eq(EVENT_DATE))).thenReturn(6L);
        when(dynamicRepository.sumTaskCount(anyCollection(), eq(306), eq(EVENT_DATE))).thenReturn(6L);

        domain.summarize(DATE);

        ArgumentCaptor<DynamicDO> captor = ArgumentCaptor.forClass(DynamicDO.class);
        verify(dynamicRepository, times(3)).upsertSummary(captor.capture());
        List<DynamicDO> rows = captor.getAllValues();
        assertEquals(2L, rowOf(rows, DynamicEnum.Type.GOODS_CHAIN_DAILY).getMetricValue());
        assertEquals(6L, rowOf(rows, DynamicEnum.Type.AI_TITLE_DAILY).getMetricValue());
        assertEquals(6L, rowOf(rows, DynamicEnum.Type.AI_TASK_SUMMARY_DAILY).getMetricValue());
        verify(dynamicRepository, never()).insertIgnoreDuplicate(any());
    }

    @Test
    @DisplayName("重复汇总按最新重算值覆盖")
    void upsertsLatestRecomputedValue() {
        when(dynamicConfigRepository.isEnabled(any())).thenReturn(true);
        when(dynamicRepository.countDistinctBizNo(anyCollection(), anyString())).thenReturn(6L, 4L);

        domain.summarize(DATE);
        domain.summarize(DATE);

        ArgumentCaptor<DynamicDO> captor = ArgumentCaptor.forClass(DynamicDO.class);
        verify(dynamicRepository, times(2)).upsertSummary(captor.capture());
        assertEquals(6L, captor.getAllValues().get(0).getMetricValue());
        assertEquals(4L, captor.getAllValues().get(1).getMetricValue());
    }

    @Test
    @DisplayName("当日无展示行不写汇总")
    void doesNotWriteWhenNoRows() {
        when(dynamicConfigRepository.isEnabled(any())).thenReturn(true);
        when(dynamicRepository.countVisibleRaw(anyCollection(), anyString())).thenReturn(0L);
        when(dynamicRepository.countDistinctBizNo(anyCollection(), anyString())).thenReturn(0L);
        when(dynamicRepository.maxMetricValue(anyCollection(), anyString())).thenReturn(null);
        when(dynamicRepository.sumTaskCount(anyCollection(), any(), anyString())).thenReturn(0L);

        domain.summarize(DATE);

        verify(dynamicRepository, never()).upsertSummary(any());
        verify(dynamicRepository, never()).insertIgnoreDuplicate(any());
    }

    @Test
    @DisplayName("同日数据不变时重复执行仍收敛为同一汇总值")
    void repeatedSummaryIsIdempotent() {
        when(dynamicConfigRepository.isEnabled(any())).thenReturn(true);
        when(dynamicRepository.countDistinctBizNo(anyCollection(), anyString())).thenReturn(6L);

        domain.summarize(DATE);
        domain.summarize(DATE);

        ArgumentCaptor<DynamicDO> captor = ArgumentCaptor.forClass(DynamicDO.class);
        verify(dynamicRepository, times(2)).upsertSummary(captor.capture());
        assertEquals(6L, captor.getAllValues().get(0).getMetricValue());
        assertEquals(6L, captor.getAllValues().get(1).getMetricValue());
    }

    private static DynamicDO rowOf(List<DynamicDO> rows, DynamicEnum.Type type) {
        return rows.stream().filter(row -> row.getEventType() == type).findFirst().orElseThrow();
    }
}
