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
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

/**
 * {@link DynamicDomainImpl#summarize} 单日汇总测试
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
        when(dynamicRepository.listRawByTypeAndDate(any(), any())).thenReturn(List.of());
    }

    @Test
    @DisplayName("308与309按数量求和, 区块链单日仍按行数")
    void sumsAiMetricsAndKeepsBlockchainRowCount() {
        when(dynamicRepository.listRawByTypeAndDate(DynamicEnum.Type.AI_TITLE_DAILY, EVENT_DATE))
                .thenReturn(List.of(raw(DynamicEnum.Type.AI_TITLE_DAILY, 3L),
                        raw(DynamicEnum.Type.AI_TITLE_DAILY, 3L)));
        when(dynamicRepository.listRawByTypeAndDate(DynamicEnum.Type.AI_TASK_SUMMARY_DAILY, EVENT_DATE))
                .thenReturn(List.of(raw(DynamicEnum.Type.AI_TASK_SUMMARY_DAILY, 1L),
                        raw(DynamicEnum.Type.AI_TASK_SUMMARY_DAILY, 1L),
                        raw(DynamicEnum.Type.AI_TASK_SUMMARY_DAILY, 3L),
                        raw(DynamicEnum.Type.AI_TASK_SUMMARY_DAILY, 1L)));
        when(dynamicRepository.listRawByTypeAndDate(DynamicEnum.Type.GOODS_CHAIN_DAILY, EVENT_DATE))
                .thenReturn(List.of(raw(DynamicEnum.Type.GOODS_CHAIN_DAILY, 5L),
                        raw(DynamicEnum.Type.GOODS_CHAIN_DAILY, 5L)));

        domain.summarize(DATE);

        ArgumentCaptor<DynamicDO> captor = ArgumentCaptor.forClass(DynamicDO.class);
        verify(dynamicRepository, times(3)).upsertSummary(captor.capture());
        List<DynamicDO> rows = captor.getAllValues();
        assertEquals(2L, rowOf(rows, DynamicEnum.Type.GOODS_CHAIN_DAILY).getMetricValue());
        assertEquals(6L, rowOf(rows, DynamicEnum.Type.AI_TITLE_DAILY).getMetricValue());
        assertEquals(6L, rowOf(rows, DynamicEnum.Type.AI_TASK_SUMMARY_DAILY).getMetricValue());
    }

    @Test
    @DisplayName("重复汇总按最新重算值覆盖")
    void upsertsLatestRecomputedValue() {
        when(dynamicRepository.listRawByTypeAndDate(DynamicEnum.Type.AI_TITLE_DAILY, EVENT_DATE))
                .thenReturn(List.of(raw(DynamicEnum.Type.AI_TITLE_DAILY, 3L),
                                raw(DynamicEnum.Type.AI_TITLE_DAILY, 3L)),
                        List.of(raw(DynamicEnum.Type.AI_TITLE_DAILY, 3L),
                                raw(DynamicEnum.Type.AI_TITLE_DAILY, 1L)));

        domain.summarize(DATE);
        domain.summarize(DATE);

        ArgumentCaptor<DynamicDO> captor = ArgumentCaptor.forClass(DynamicDO.class);
        verify(dynamicRepository, times(2)).upsertSummary(captor.capture());
        assertEquals(6L, captor.getAllValues().get(0).getMetricValue());
        assertEquals(4L, captor.getAllValues().get(1).getMetricValue());
    }

    @Test
    @DisplayName("当日无隐藏行不写汇总")
    void doesNotWriteWhenNoRows() {
        domain.summarize(DATE);

        verify(dynamicRepository, never()).upsertSummary(any());
        verify(dynamicRepository, never()).insertIgnoreDuplicate(any());
    }

    @Test
    @DisplayName("同日数据不变时重复执行仍收敛为同一汇总值")
    void repeatedSummaryIsIdempotent() {
        when(dynamicRepository.listRawByTypeAndDate(DynamicEnum.Type.AI_TITLE_DAILY, EVENT_DATE))
                .thenReturn(List.of(raw(DynamicEnum.Type.AI_TITLE_DAILY, 3L),
                        raw(DynamicEnum.Type.AI_TITLE_DAILY, 3L)));

        domain.summarize(DATE);
        domain.summarize(DATE);

        ArgumentCaptor<DynamicDO> captor = ArgumentCaptor.forClass(DynamicDO.class);
        verify(dynamicRepository, times(2)).upsertSummary(captor.capture());
        assertEquals(6L, captor.getAllValues().get(0).getMetricValue());
        assertEquals(6L, captor.getAllValues().get(1).getMetricValue());
    }

    private static DynamicDO raw(DynamicEnum.Type type, Long metricValue) {
        DynamicDO row = new DynamicDO();
        row.setEventType(type);
        row.setKind(DynamicEnum.Kind.RAW);
        row.setVisible(false);
        row.setBizNo("task-1");
        row.setMetricValue(metricValue);
        row.setEventDate(EVENT_DATE);
        return row;
    }

    private static DynamicDO rowOf(List<DynamicDO> rows, DynamicEnum.Type type) {
        return rows.stream().filter(row -> row.getEventType() == type).findFirst().orElseThrow();
    }
}
