package com.newzkl.platform.plugin.bi.domain.service.impl;

import com.newzkl.platform.base.common.ddd.model.enums.account.AccountEnum;
import com.newzkl.platform.plugin.bi.domain.service.BiEventWriteDomain;
import com.newzkl.platform.plugin.bi.infrastructure.entity.BIBaseDO;
import com.newzkl.platform.plugin.bi.infrastructure.entity.admin.AiOverviewDO;
import com.newzkl.platform.plugin.bi.model.enums.BiEventType;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.time.LocalDateTime;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.ArgumentMatchers.isNull;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
@DisplayName("AI 智能中心概览事件写入")
class AdminEventDomainImplAiTest {

    private static final Long ACCOUNT_ID = 123L;
    private static final String TASK_NO = "task-1001";
    private static final LocalDateTime FINISH_TIME = LocalDateTime.of(2026, 11, 25, 10, 30);

    @Mock
    private BiEventWriteDomain eventWriteDomain;

    private AdminEventDomainImpl domain;

    @BeforeEach
    void setUp() {
        domain = new AdminEventDomainImpl(eventWriteDomain);
    }

    @Test
    @DisplayName("任务创建只累计调用次数, 不再累计生成内容数量")
    void onAiGenerateOnlyCountsCall() {
        when(eventWriteDomain.write(any(), any(), any(), any(), any(), any(), any())).thenReturn(true);

        domain.onAiGenerate(ACCOUNT_ID, TASK_NO, FINISH_TIME);

        ArgumentCaptor<BIBaseDO> rowCaptor = ArgumentCaptor.forClass(BIBaseDO.class);
        ArgumentCaptor<BiEventType> typeCaptor = ArgumentCaptor.forClass(BiEventType.class);
        ArgumentCaptor<String> eventIdCaptor = ArgumentCaptor.forClass(String.class);
        verify(eventWriteDomain).write(rowCaptor.capture(), eq(AccountEnum.Client.ADMIN), eq(ACCOUNT_ID),
                isNull(), typeCaptor.capture(), eq(FINISH_TIME), eventIdCaptor.capture());

        AiOverviewDO row = (AiOverviewDO) rowCaptor.getValue();
        assertEquals(1, row.getCallCount());
        assertNull(row.getContentCount());
        assertEquals(BiEventType.AI_GENERATE, typeCaptor.getValue());
        assertEquals(TASK_NO, eventIdCaptor.getValue());
    }

    @Test
    @DisplayName("生图完成按转存张数累计生成内容数量")
    void onAiTaskFinishCountsImageQuantity() {
        when(eventWriteDomain.write(any(), any(), any(), any(), any(), any(), any())).thenReturn(true);

        domain.onAiTaskFinish(ACCOUNT_ID, "SCENE", 5, TASK_NO, FINISH_TIME);

        ArgumentCaptor<BIBaseDO> rowCaptor = ArgumentCaptor.forClass(BIBaseDO.class);
        ArgumentCaptor<BiEventType> typeCaptor = ArgumentCaptor.forClass(BiEventType.class);
        ArgumentCaptor<String> eventIdCaptor = ArgumentCaptor.forClass(String.class);
        verify(eventWriteDomain).write(rowCaptor.capture(), eq(AccountEnum.Client.ADMIN), eq(ACCOUNT_ID),
                isNull(), typeCaptor.capture(), eq(FINISH_TIME), eventIdCaptor.capture());

        AiOverviewDO row = (AiOverviewDO) rowCaptor.getValue();
        assertEquals(5, row.getContentCount());
        assertNull(row.getCallCount());
        assertEquals(BiEventType.AI_TASK_FINISH, typeCaptor.getValue());
        assertEquals("ai:finish:" + TASK_NO, eventIdCaptor.getValue());
        assertNotEquals(TASK_NO, eventIdCaptor.getValue());
    }

    @Test
    @DisplayName("生视频完成按批次成功条数累计生成内容数量")
    void onAiTaskFinishCountsVideoQuantity() {
        when(eventWriteDomain.write(any(), any(), any(), any(), any(), any(), any())).thenReturn(true);

        domain.onAiTaskFinish(ACCOUNT_ID, "VIDEO_GENERATE", 2, TASK_NO, FINISH_TIME);

        ArgumentCaptor<BIBaseDO> rowCaptor = ArgumentCaptor.forClass(BIBaseDO.class);
        verify(eventWriteDomain).write(rowCaptor.capture(), eq(AccountEnum.Client.ADMIN), eq(ACCOUNT_ID),
                isNull(), eq(BiEventType.AI_TASK_FINISH), eq(FINISH_TIME), eq("ai:finish:" + TASK_NO));

        AiOverviewDO row = (AiOverviewDO) rowCaptor.getValue();
        assertEquals(2, row.getContentCount());
    }

    @Test
    @DisplayName("标题生成完成不计入生成内容数量")
    void onAiTaskFinishIgnoresTitleScene() {
        domain.onAiTaskFinish(ACCOUNT_ID, "PRODUCT_TITLE", 3, TASK_NO, FINISH_TIME);

        verifyNoInteractions(eventWriteDomain);
    }

    @Test
    @DisplayName("未知场景完成不计入生成内容数量")
    void onAiTaskFinishIgnoresUnknownScene() {
        domain.onAiTaskFinish(ACCOUNT_ID, "UNKNOWN_SCENE", 1, TASK_NO, FINISH_TIME);

        verifyNoInteractions(eventWriteDomain);
    }

    @Test
    @DisplayName("场景为空完成事件跳过")
    void onAiTaskFinishSkipsBlankScene() {
        domain.onAiTaskFinish(ACCOUNT_ID, null, 1, TASK_NO, FINISH_TIME);

        verifyNoInteractions(eventWriteDomain);
    }

    @Test
    @DisplayName("成功数量为空或非正数完成事件跳过")
    void onAiTaskFinishSkipsNonPositiveQuantity() {
        domain.onAiTaskFinish(ACCOUNT_ID, "SCENE", null, TASK_NO, FINISH_TIME);
        domain.onAiTaskFinish(ACCOUNT_ID, "SCENE", 0, TASK_NO, FINISH_TIME);

        verify(eventWriteDomain, never()).write(any(), any(), any(), any(), any(), any(), any());
    }

    @Test
    @DisplayName("任务号为空无法幂等, 完成事件跳过")
    void onAiTaskFinishSkipsBlankTaskNo() {
        domain.onAiTaskFinish(ACCOUNT_ID, "SCENE", 1, " ", FINISH_TIME);

        verifyNoInteractions(eventWriteDomain);
    }
}
