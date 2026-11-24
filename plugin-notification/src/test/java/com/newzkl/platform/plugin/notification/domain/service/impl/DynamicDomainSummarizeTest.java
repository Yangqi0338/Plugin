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
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

/**
 * {@link DynamicDomainImpl#summarize} 统计聚合口径测试
 *
 * @author noah
 */
@DisplayName("动态单日统计聚合")
@ExtendWith(MockitoExtension.class)
class DynamicDomainSummarizeTest {

    private static final String DATE = "2026-11-24";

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
    @DisplayName("计数口径: 上链条数与核验次数按可见行数聚合")
    void countMode() {
        when(dynamicConfigRepository.isEnabled(any())).thenReturn(true);
        when(dynamicRepository.countVisibleRaw(eq(List.of(101)), anyString())).thenReturn(3L);
        when(dynamicRepository.countVisibleRaw(eq(List.of(201, 202, 203)), anyString())).thenReturn(7L);

        domain.summarize(LocalDate.parse(DATE));

        ArgumentCaptor<DynamicDO> captor = ArgumentCaptor.forClass(DynamicDO.class);
        verify(dynamicRepository, org.mockito.Mockito.times(2)).upsertSummary(captor.capture());
        List<DynamicDO> rows = captor.getAllValues();
        assertEquals(DynamicEnum.Type.GOODS_CHAIN_DAILY, rows.get(0).getEventType());
        assertEquals(3L, rows.get(0).getMetricValue());
        assertEquals(DynamicEnum.Type.VERIFY_BATCH_DAILY, rows.get(1).getEventType());
        assertEquals(7L, rows.get(1).getMetricValue());
    }

    @Test
    @DisplayName("去重单号口径: AI标题单日按 distinct biz_no 聚合")
    void distinctMode() {
        when(dynamicConfigRepository.isEnabled(any())).thenReturn(true);
        when(dynamicRepository.countDistinctBizNo(anyCollection(), anyString())).thenReturn(9L);

        domain.summarize(LocalDate.parse(DATE));

        ArgumentCaptor<DynamicDO> captor = ArgumentCaptor.forClass(DynamicDO.class);
        verify(dynamicRepository, org.mockito.Mockito.times(1)).upsertSummary(captor.capture());
        assertEquals(DynamicEnum.Type.AI_TITLE_DAILY, captor.getValue().getEventType());
        assertEquals(9L, captor.getValue().getMetricValue());
    }

    @Test
    @DisplayName("任务计次口径: AI任务汇总按去重任务计次, 视频批次按条数")
    void taskCountMode() {
        when(dynamicConfigRepository.isEnabled(any())).thenReturn(true);
        when(dynamicRepository.sumTaskCount(anyCollection(),
                eq(DynamicEnum.Type.AI_VIDEO_BATCH.getCode()), anyString())).thenReturn(5L);

        domain.summarize(LocalDate.parse(DATE));

        ArgumentCaptor<DynamicDO> captor = ArgumentCaptor.forClass(DynamicDO.class);
        verify(dynamicRepository, org.mockito.Mockito.times(1)).upsertSummary(captor.capture());
        assertEquals(DynamicEnum.Type.AI_TASK_SUMMARY_DAILY, captor.getValue().getEventType());
        assertEquals(5L, captor.getValue().getMetricValue());
    }

    @Test
    @DisplayName("最大值口径: 区块高度取当日最大, 无高度数据不写汇总行")
    void maxMode() {
        when(dynamicConfigRepository.isEnabled(any())).thenReturn(true);
        when(dynamicRepository.maxMetricValue(anyCollection(), anyString())).thenReturn(8848L).thenReturn(null);

        domain.summarize(LocalDate.parse(DATE));

        ArgumentCaptor<DynamicDO> captor = ArgumentCaptor.forClass(DynamicDO.class);
        verify(dynamicRepository, org.mockito.Mockito.times(1)).upsertSummary(captor.capture());
        assertEquals(DynamicEnum.Type.BLOCK_HEIGHT_DAILY, captor.getValue().getEventType());
        assertEquals(8848L, captor.getValue().getMetricValue());
    }

    @Test
    @DisplayName("类型开关关闭不聚合, 指标为 0 不写汇总行")
    void guardSkip() {
        when(dynamicConfigRepository.isEnabled(any())).thenReturn(false);
        when(dynamicConfigRepository.isEnabled(DynamicEnum.Type.VERIFY_BATCH_DAILY.getCode())).thenReturn(true);
        when(dynamicRepository.countVisibleRaw(anyCollection(), anyString())).thenReturn(0L);

        domain.summarize(LocalDate.parse(DATE));

        verify(dynamicRepository, never()).upsertSummary(any());
        verify(dynamicRepository, never()).countDistinctBizNo(anyCollection(), anyString());
        verify(dynamicRepository, never()).maxMetricValue(anyCollection(), anyString());
        verify(dynamicRepository, never()).sumTaskCount(anyCollection(), any(), anyString());
    }
}
