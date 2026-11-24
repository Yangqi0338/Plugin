package com.newzkl.platform.plugin.notification.domain.service.impl;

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

import java.time.LocalDateTime;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

/**
 * {@link DynamicDomainImpl#collectAi} 动态写入测试
 *
 * @author noah
 */
@DisplayName("AI 任务完成事件转写动态")
@ExtendWith(MockitoExtension.class)
class DynamicDomainAiCollectTest {

    private static final long ACCOUNT_ID = 12345612L;

    private static final LocalDateTime FINISH_TIME = LocalDateTime.of(2026, 11, 23, 10, 0);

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
    @DisplayName("详情页套图完成落供应商营销图+AI任务汇总")
    void collectDetailImage() {
        domain.collectAi(event("1001", AiTaskFinishEvent.SCENE_IMAGE_DETAIL, 5, null));

        List<DynamicDO> rows = capturedRows(2);
        DynamicDO supplier = rowOf(rows, DynamicEnum.Type.AI_IMAGE_SUPPLIER);
        assertEquals("12345612", supplier.getDisplayNo());
        assertEquals(5L, supplier.getMetricValue());
        assertEquals("1001", supplier.getBizNo());
        assertEquals(1, supplier.getAccountType());
        assertTrue(supplier.getVisible());

        DynamicDO summary = rowOf(rows, DynamicEnum.Type.AI_TASK_SUMMARY_DAILY);
        assertEquals("1001", summary.getBizNo());
        assertEquals(1L, summary.getMetricValue());
        assertTrue(!summary.getVisible());
    }

    @Test
    @DisplayName("场景图完成落场景图+AI任务汇总, 不写供应商营销图")
    void collectSceneImage() {
        domain.collectAi(event("1002", AiTaskFinishEvent.SCENE_IMAGE_SCENE, 4, null));

        List<DynamicDO> rows = capturedRows(2);
        DynamicDO scene = rowOf(rows, DynamicEnum.Type.AI_IMAGE_SCENE);
        assertNull(scene.getDisplayNo());
        assertEquals(4L, scene.getMetricValue());
        assertTrue(rows.stream().noneMatch(row -> row.getEventType() == DynamicEnum.Type.AI_IMAGE_SUPPLIER));

        DynamicDO summary = rowOf(rows, DynamicEnum.Type.AI_TASK_SUMMARY_DAILY);
        assertEquals(1L, summary.getMetricValue());
    }

    @Test
    @DisplayName("主图套图带商品ID落主图优化+AI任务汇总")
    void collectMainImageWithSpu() {
        domain.collectAi(event("1003", AiTaskFinishEvent.SCENE_IMAGE_MAIN, 5, 6234L));

        List<DynamicDO> rows = capturedRows(2);
        DynamicDO main = rowOf(rows, DynamicEnum.Type.AI_IMAGE_MAIN_OPT);
        assertEquals("6234", main.getDisplayNo());
        assertNull(main.getMetricValue());

        DynamicDO summary = rowOf(rows, DynamicEnum.Type.AI_TASK_SUMMARY_DAILY);
        assertEquals(1L, summary.getMetricValue());
    }

    @Test
    @DisplayName("主图套图无商品ID只落AI任务汇总")
    void collectMainImageWithoutSpu() {
        domain.collectAi(event("1004", AiTaskFinishEvent.SCENE_IMAGE_MAIN, 5, null));

        List<DynamicDO> rows = capturedRows(1);
        DynamicDO summary = rowOf(rows, DynamicEnum.Type.AI_TASK_SUMMARY_DAILY);
        assertEquals("1004", summary.getBizNo());
        assertEquals(1L, summary.getMetricValue());
    }

    @Test
    @DisplayName("标题带商品ID落标题方案+标题单日+AI任务汇总")
    void collectTitleWithSpu() {
        domain.collectAi(event("1005", AiTaskFinishEvent.SCENE_TITLE, 3, 4234L));

        List<DynamicDO> rows = capturedRows(3);
        DynamicDO title = rowOf(rows, DynamicEnum.Type.AI_TITLE_SPU);
        assertEquals("4234", title.getDisplayNo());
        assertEquals(3L, title.getMetricValue());

        DynamicDO daily = rowOf(rows, DynamicEnum.Type.AI_TITLE_DAILY);
        assertEquals(3L, daily.getMetricValue());
        assertTrue(!daily.getVisible());

        DynamicDO summary = rowOf(rows, DynamicEnum.Type.AI_TASK_SUMMARY_DAILY);
        assertEquals(1L, summary.getMetricValue());
    }

    @Test
    @DisplayName("标题无商品ID只落标题单日+AI任务汇总")
    void collectTitleWithoutSpu() {
        domain.collectAi(event("1006", AiTaskFinishEvent.SCENE_TITLE, 3, null));

        List<DynamicDO> rows = capturedRows(2);
        assertTrue(rows.stream().noneMatch(row -> row.getEventType() == DynamicEnum.Type.AI_TITLE_SPU));
        assertEquals(3L, rowOf(rows, DynamicEnum.Type.AI_TITLE_DAILY).getMetricValue());
        assertEquals(1L, rowOf(rows, DynamicEnum.Type.AI_TASK_SUMMARY_DAILY).getMetricValue());
    }

    @Test
    @DisplayName("视频批次带商品ID落带货视频+供应商推广+SPU讲解+AI任务汇总")
    void collectVideoWithSpu() {
        domain.collectAi(videoEvent("batch-1", 2, 7641L));

        List<DynamicDO> rows = capturedRows(4);
        DynamicDO batch = rowOf(rows, DynamicEnum.Type.AI_VIDEO_BATCH);
        assertEquals(2L, batch.getMetricValue());
        assertEquals(15, batch.getDurationSeconds());
        assertNull(batch.getDisplayNo());

        DynamicDO supplier = rowOf(rows, DynamicEnum.Type.AI_VIDEO_SUPPLIER);
        assertEquals("12345612", supplier.getDisplayNo());
        assertEquals(2L, supplier.getMetricValue());

        DynamicDO spu = rowOf(rows, DynamicEnum.Type.AI_VIDEO_SPU);
        assertEquals("7641", spu.getDisplayNo());

        DynamicDO summary = rowOf(rows, DynamicEnum.Type.AI_TASK_SUMMARY_DAILY);
        assertEquals(2L, summary.getMetricValue());
    }

    @Test
    @DisplayName("视频批次无商品ID跳过SPU讲解")
    void collectVideoWithoutSpu() {
        domain.collectAi(videoEvent("batch-2", 3, null));

        List<DynamicDO> rows = capturedRows(3);
        assertTrue(rows.stream().noneMatch(row -> row.getEventType() == DynamicEnum.Type.AI_VIDEO_SPU));
        assertEquals(3L, rowOf(rows, DynamicEnum.Type.AI_VIDEO_BATCH).getMetricValue());
        assertEquals(3L, rowOf(rows, DynamicEnum.Type.AI_VIDEO_SUPPLIER).getMetricValue());
        assertEquals(3L, rowOf(rows, DynamicEnum.Type.AI_TASK_SUMMARY_DAILY).getMetricValue());
    }

    @Test
    @DisplayName("类型开关关闭只跳过该类型, 其他类型继续落行")
    void collectSwitchOff() {
        when(dynamicConfigRepository.isEnabled(DynamicEnum.Type.AI_IMAGE_SUPPLIER.getCode())).thenReturn(false);
        domain.collectAi(event("1007", AiTaskFinishEvent.SCENE_IMAGE_DETAIL, 5, null));
        verify(dynamicRepository, times(1)).insertIgnoreDuplicate(any());

        when(dynamicConfigRepository.isEnabled(DynamicEnum.Type.AI_VIDEO_BATCH.getCode())).thenReturn(false);
        domain.collectAi(videoEvent("batch-3", 2, 7641L));
        verify(dynamicRepository, times(4)).insertIgnoreDuplicate(any());
    }

    @Test
    @DisplayName("未知场景与空事件不落行")
    void collectGuard() {
        domain.collectAi(event("1008", AiTaskFinishEvent.SCENE_IMAGE_DETAIL, 5, null));
        verify(dynamicRepository, times(2)).insertIgnoreDuplicate(any());

        domain.collectAi(new AiTaskFinishEvent("1009", ACCOUNT_ID, "UNKNOWN", 1, null, FINISH_TIME, null, null));
        verify(dynamicRepository, times(2)).insertIgnoreDuplicate(any());

        domain.collectAi(null);
        verify(dynamicRepository, times(2)).insertIgnoreDuplicate(any());
    }

    private List<DynamicDO> capturedRows(int expected) {
        ArgumentCaptor<DynamicDO> captor = ArgumentCaptor.forClass(DynamicDO.class);
        verify(dynamicRepository, times(expected)).insertIgnoreDuplicate(captor.capture());
        return captor.getAllValues();
    }

    private static AiTaskFinishEvent event(String taskNo, String scene, Integer quantity, Long spuId) {
        return new AiTaskFinishEvent(taskNo, ACCOUNT_ID, scene, quantity, spuId, FINISH_TIME, null, null);
    }

    private static AiTaskFinishEvent videoEvent(String batchNo, Integer quantity, Long spuId) {
        return new AiTaskFinishEvent(batchNo, ACCOUNT_ID, AiTaskFinishEvent.SCENE_VIDEO, quantity, spuId,
                FINISH_TIME, batchNo, 15);
    }

    private static DynamicDO rowOf(List<DynamicDO> rows, DynamicEnum.Type type) {
        return rows.stream().filter(row -> row.getEventType() == type).findFirst().orElseThrow();
    }
}
