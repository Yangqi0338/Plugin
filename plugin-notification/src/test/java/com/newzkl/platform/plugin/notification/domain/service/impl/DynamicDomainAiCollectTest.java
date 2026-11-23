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
import static org.mockito.Mockito.never;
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
    @DisplayName("场景图完成落供应商营销图+场景图择优+AI任务汇总三行")
    void collectSceneImage() {
        AiTaskFinishEvent event = new AiTaskFinishEvent("1001", 1234561234L,
                AiTaskFinishEvent.SCENE_IMAGE_SCENE, 6, null, LocalDateTime.of(2026, 11, 23, 10, 0));

        domain.collectAi(event);

        ArgumentCaptor<DynamicDO> captor = ArgumentCaptor.forClass(DynamicDO.class);
        verify(dynamicRepository, times(3)).insertIgnoreDuplicate(captor.capture());
        List<DynamicDO> rows = captor.getAllValues();

        DynamicDO supplier = rowOf(rows, DynamicEnum.Type.AI_IMAGE_SUPPLIER);
        assertEquals("12****1234", supplier.getDisplayNo());
        assertEquals(6L, supplier.getMetricValue());
        assertEquals("1001", supplier.getBizNo());
        assertEquals(1, supplier.getAccountType());
        assertTrue(supplier.getVisible());

        DynamicDO scene = rowOf(rows, DynamicEnum.Type.AI_IMAGE_SCENE);
        assertNull(scene.getDisplayNo());
        assertEquals(6L, scene.getMetricValue());

        DynamicDO summary = rowOf(rows, DynamicEnum.Type.AI_TASK_SUMMARY_DAILY);
        assertEquals("1001", summary.getBizNo());
        assertNull(summary.getMetricValue());
        assertTrue(!summary.getVisible());
    }

    @Test
    @DisplayName("主图套图无SPU绑定只落AI任务汇总隐藏行")
    void collectMainImageWithoutSpu() {
        AiTaskFinishEvent event = new AiTaskFinishEvent("1002", 1234561234L,
                AiTaskFinishEvent.SCENE_IMAGE_MAIN, 5, null, LocalDateTime.of(2026, 11, 23, 10, 0));

        domain.collectAi(event);

        ArgumentCaptor<DynamicDO> captor = ArgumentCaptor.forClass(DynamicDO.class);
        verify(dynamicRepository, times(1)).insertIgnoreDuplicate(captor.capture());
        assertEquals(DynamicEnum.Type.AI_TASK_SUMMARY_DAILY, captor.getValue().getEventType());
        assertNull(captor.getValue().getMetricValue());
    }

    @Test
    @DisplayName("生视频完成带SPU落供应商推广+SPU讲解+AI任务汇总")
    void collectVideoWithSpu() {
        AiTaskFinishEvent event = new AiTaskFinishEvent("1003", 1234561234L,
                AiTaskFinishEvent.SCENE_VIDEO, 3, 12346243L, LocalDateTime.of(2026, 11, 23, 10, 0));

        domain.collectAi(event);

        ArgumentCaptor<DynamicDO> captor = ArgumentCaptor.forClass(DynamicDO.class);
        verify(dynamicRepository, times(3)).insertIgnoreDuplicate(captor.capture());
        List<DynamicDO> rows = captor.getAllValues();

        DynamicDO supplier = rowOf(rows, DynamicEnum.Type.AI_VIDEO_SUPPLIER);
        assertEquals("12****1234", supplier.getDisplayNo());
        assertEquals(3L, supplier.getMetricValue());

        DynamicDO spu = rowOf(rows, DynamicEnum.Type.AI_VIDEO_SPU);
        assertEquals("SPU****6243", spu.getDisplayNo());
        assertNull(spu.getMetricValue());
    }

    @Test
    @DisplayName("标题完成只落AI标题单日隐藏行")
    void collectTitle() {
        AiTaskFinishEvent event = new AiTaskFinishEvent("1004", 1234561234L,
                AiTaskFinishEvent.SCENE_TITLE, 1, null, LocalDateTime.of(2026, 11, 23, 10, 0));

        domain.collectAi(event);

        ArgumentCaptor<DynamicDO> captor = ArgumentCaptor.forClass(DynamicDO.class);
        verify(dynamicRepository, times(1)).insertIgnoreDuplicate(captor.capture());
        DynamicDO row = captor.getValue();
        assertEquals(DynamicEnum.Type.AI_TITLE_DAILY, row.getEventType());
        assertEquals("1004", row.getBizNo());
        assertTrue(!row.getVisible());
    }

    @Test
    @DisplayName("类型开关关闭不落行, 未知场景不落行, 异常自兜不抛")
    void collectGuard() {
        when(dynamicConfigRepository.isEnabled(DynamicEnum.Type.AI_IMAGE_SUPPLIER.getCode())).thenReturn(false);
        domain.collectAi(new AiTaskFinishEvent("1005", 1L, AiTaskFinishEvent.SCENE_IMAGE_SCENE, 6, null,
                LocalDateTime.of(2026, 11, 23, 10, 0)));
        verify(dynamicRepository, times(2)).insertIgnoreDuplicate(any());

        domain.collectAi(new AiTaskFinishEvent("1006", 1L, "UNKNOWN", 1, null,
                LocalDateTime.of(2026, 11, 23, 10, 0)));
        verify(dynamicRepository, times(2)).insertIgnoreDuplicate(any());

        domain.collectAi(null);
        verify(dynamicRepository, times(2)).insertIgnoreDuplicate(any());
    }

    private static DynamicDO rowOf(List<DynamicDO> rows, DynamicEnum.Type type) {
        return rows.stream().filter(row -> row.getEventType() == type).findFirst().orElseThrow();
    }
}
