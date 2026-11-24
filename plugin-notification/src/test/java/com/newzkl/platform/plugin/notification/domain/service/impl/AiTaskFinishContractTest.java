package com.newzkl.platform.plugin.notification.domain.service.impl;

import cn.hutool.json.JSONUtil;
import com.newzkl.platform.plugin.notification.domain.adapt.repository.DynamicConfigRepository;
import com.newzkl.platform.plugin.notification.domain.adapt.repository.DynamicRepository;
import com.newzkl.platform.plugin.notification.infrastructure.entity.DynamicDO;
import com.newzkl.platform.plugin.notification.model.enums.DynamicEnum;
import com.newzkl.platform.plugin.notification.model.event.AiTaskFinishEvent;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

/**
 * AI 完成事件跨仓 JSON 契约测试
 *
 * <p>按 Base 生产端字段名构造原始 JSON, 验证 plugin-notification 消费后落行动态正确</p>
 *
 * @author noah
 */
@DisplayName("AI 完成事件 JSON 契约")
@ExtendWith(MockitoExtension.class)
class AiTaskFinishContractTest {

    @Mock
    private DynamicRepository dynamicRepository;

    @Mock
    private DynamicConfigRepository dynamicConfigRepository;

    private DynamicDomainImpl domain;

    @BeforeEach
    void setUp() {
        domain = new DynamicDomainImpl(dynamicRepository, dynamicConfigRepository);
        when(dynamicConfigRepository.isEnabled(any())).thenReturn(true);
    }

    @Test
    @DisplayName("生图详情页套图 JSON 消费为供应商营销图+AI任务汇总")
    void detailImageContract() {
        AiTaskFinishEvent event = JSONUtil.toBean("""
                {"taskNo":"1001","accountId":12345612,"scene":"DETAIL_PAGE_SET","quantity":5,
                "spuId":null,"finishTime":"2026-11-23 10:00:00","batchNo":null,"durationSeconds":null}
                """, AiTaskFinishEvent.class);
        domain.collectAi(event);

        List<DynamicDO> rows = capturedRows(2);
        assertEquals("12345612", rowOf(rows, DynamicEnum.Type.AI_IMAGE_SUPPLIER).getDisplayNo());
        assertEquals(5L, rowOf(rows, DynamicEnum.Type.AI_IMAGE_SUPPLIER).getMetricValue());
        assertEquals(1L, rowOf(rows, DynamicEnum.Type.AI_TASK_SUMMARY_DAILY).getMetricValue());
    }

    @Test
    @DisplayName("视频批次 JSON 消费为带货视频+供应商推广+SPU讲解+AI任务汇总")
    void videoBatchContract() {
        AiTaskFinishEvent event = JSONUtil.toBean("""
                {"taskNo":"batch-1","accountId":12345612,"scene":"VIDEO_GENERATE","quantity":2,
                "spuId":7641,"finishTime":"2026-11-23 10:00:00","batchNo":"batch-1","durationSeconds":15}
                """, AiTaskFinishEvent.class);
        domain.collectAi(event);

        List<DynamicDO> rows = capturedRows(4);
        DynamicDO batch = rowOf(rows, DynamicEnum.Type.AI_VIDEO_BATCH);
        assertEquals(2L, batch.getMetricValue());
        assertEquals(15, batch.getDurationSeconds());
        assertEquals("7641", rowOf(rows, DynamicEnum.Type.AI_VIDEO_SPU).getDisplayNo());
        assertEquals(2L, rowOf(rows, DynamicEnum.Type.AI_TASK_SUMMARY_DAILY).getMetricValue());
    }

    @Test
    @DisplayName("标题 JSON 消费为标题方案+标题单日+AI任务汇总")
    void titleContract() {
        AiTaskFinishEvent event = JSONUtil.toBean("""
                {"taskNo":"1005","accountId":12345612,"scene":"PRODUCT_TITLE","quantity":3,
                "spuId":4234,"finishTime":"2026-11-23 10:00:00","batchNo":null,"durationSeconds":null}
                """, AiTaskFinishEvent.class);
        domain.collectAi(event);

        List<DynamicDO> rows = capturedRows(3);
        assertEquals("4234", rowOf(rows, DynamicEnum.Type.AI_TITLE_SPU).getDisplayNo());
        assertEquals(3L, rowOf(rows, DynamicEnum.Type.AI_TITLE_DAILY).getMetricValue());
        assertEquals(1L, rowOf(rows, DynamicEnum.Type.AI_TASK_SUMMARY_DAILY).getMetricValue());
    }

    private List<DynamicDO> capturedRows(int expected) {
        ArgumentCaptor<DynamicDO> captor = ArgumentCaptor.forClass(DynamicDO.class);
        verify(dynamicRepository, times(expected)).insertIgnoreDuplicate(captor.capture());
        return captor.getAllValues();
    }

    private static DynamicDO rowOf(List<DynamicDO> rows, DynamicEnum.Type type) {
        return rows.stream().filter(row -> row.getEventType() == type).findFirst().orElseThrow();
    }
}
