package com.newzkl.platform.plugin.bi.domain.service.impl;

import com.newzkl.platform.base.common.ddd.model.enums.account.AccountEnum;
import com.newzkl.platform.plugin.bi.domain.adapt.api.LearningContentApi;
import com.newzkl.platform.plugin.bi.domain.service.BiEventWriteDomain;
import com.newzkl.platform.plugin.bi.infrastructure.entity.BIBaseDO;
import com.newzkl.platform.plugin.bi.infrastructure.entity.admin.LearningVisitPvDO;
import com.newzkl.platform.plugin.bi.infrastructure.entity.admin.LearningVisitUvDO;
import com.newzkl.platform.plugin.bi.model.enums.BiEventType;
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
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
@DisplayName("学习内容访问事件写入")
class LearningVisitEventDomainImplTest {

    private static final Long COURSE_ID = 7L;
    private static final Long ACCOUNT_ID = 100L;
    private static final LocalDateTime VISIT_TIME = LocalDateTime.of(2025, 3, 1, 10, 30);
    private static final String STAT_DATE = "2025-03-01";
    private static final String EVENT_ID = "evt-1";

    @Mock
    private BiEventWriteDomain eventWriteDomain;

    @Mock
    private LearningContentApi learningContentApi;

    private LearningVisitEventDomainImpl domain;

    @BeforeEach
    void setUp() {
        domain = new LearningVisitEventDomainImpl(eventWriteDomain, learningContentApi);
    }

    @Test
    @DisplayName("访问事件 fan-out 写 PV 与 UV 两行, UV 首插成功触发热度累加")
    void shouldWritePvAndUvAndBonusOnFirstUv() {
        when(eventWriteDomain.write(any(), any(), any(), any(), any(), any(), any())).thenReturn(true);

        domain.onVisit(COURSE_ID, ACCOUNT_ID, VISIT_TIME, EVENT_ID);

        ArgumentCaptor<BIBaseDO> captor = ArgumentCaptor.forClass(BIBaseDO.class);
        ArgumentCaptor<BiEventType> eventTypeCaptor = ArgumentCaptor.forClass(BiEventType.class);
        ArgumentCaptor<String> eventIdCaptor = ArgumentCaptor.forClass(String.class);
        verify(eventWriteDomain, times(2)).write(captor.capture(), eq(AccountEnum.Client.ADMIN), any(),
                eq(COURSE_ID), eventTypeCaptor.capture(), any(), eventIdCaptor.capture());
        List<BIBaseDO> rows = captor.getAllValues();

        LearningVisitPvDO pv = (LearningVisitPvDO) rows.get(0);
        assertEquals(COURSE_ID, pv.getCourseId());
        assertEquals(1L, pv.getPvCount());
        assertEquals(BiEventType.LEARNING_VISIT_PV, eventTypeCaptor.getAllValues().get(0));
        assertEquals(EVENT_ID, eventIdCaptor.getAllValues().get(0));

        LearningVisitUvDO uv = (LearningVisitUvDO) rows.get(1);
        assertEquals(COURSE_ID, uv.getCourseId());
        assertEquals(ACCOUNT_ID, uv.getAccountId());
        assertEquals(STAT_DATE, uv.getStatDate());
        assertEquals(BiEventType.LEARNING_VISIT_UV, eventTypeCaptor.getAllValues().get(1));
        // UV 行幂等键 = 业务键 内容/账号/统计日
        assertEquals("visit:" + COURSE_ID + ":" + STAT_DATE + ":" + ACCOUNT_ID, eventIdCaptor.getAllValues().get(1));

        verify(learningContentApi).incrVisitHeat(COURSE_ID);
    }

    @Test
    @DisplayName("UV 幂等命中(同账号同日重复访问)不触发热度累加")
    void shouldSkipBonusOnDuplicateUv() {
        when(eventWriteDomain.write(any(), any(), any(), any(), any(), any(), any())).thenReturn(false);

        domain.onVisit(COURSE_ID, ACCOUNT_ID, VISIT_TIME, EVENT_ID);

        verify(eventWriteDomain, times(2)).write(any(), any(), any(), any(), any(), any(), any());
        verify(learningContentApi, never()).incrVisitHeat(any());
    }

    @Test
    @DisplayName("账号为空只写 PV, UV 跳过且不触发热度累加")
    void shouldSkipUvWhenAccountMissing() {
        domain.onVisit(COURSE_ID, null, VISIT_TIME, EVENT_ID);

        ArgumentCaptor<BiEventType> eventTypeCaptor = ArgumentCaptor.forClass(BiEventType.class);
        verify(eventWriteDomain, times(1)).write(any(), any(), any(), any(), eventTypeCaptor.capture(),
                any(), any());
        assertEquals(BiEventType.LEARNING_VISIT_PV, eventTypeCaptor.getValue());
        verifyNoInteractions(learningContentApi);
    }

    @Test
    @DisplayName("内容主键为空整事件跳过")
    void shouldSkipWhenCourseIdMissing() {
        domain.onVisit(null, ACCOUNT_ID, VISIT_TIME, EVENT_ID);

        verify(eventWriteDomain, never()).write(any(), any(), any(), any(), any(), any(), any());
        verifyNoInteractions(learningContentApi);
    }

    @Test
    @DisplayName("迟到消息按访问时间推导统计日与幂等键")
    void shouldUseVisitTimeForLateMessage() {
        LocalDateTime lateVisit = LocalDateTime.of(2025, 2, 20, 23, 59);
        when(eventWriteDomain.write(any(), any(), any(), any(), any(), any(), any())).thenReturn(true);

        domain.onVisit(COURSE_ID, ACCOUNT_ID, lateVisit, EVENT_ID);

        ArgumentCaptor<String> eventIdCaptor = ArgumentCaptor.forClass(String.class);
        verify(eventWriteDomain, times(2)).write(any(), any(), any(), any(), any(),
                eq(lateVisit), eventIdCaptor.capture());
        assertTrue(eventIdCaptor.getAllValues().get(1)
                .contains("visit:" + COURSE_ID + ":2025-02-20:" + ACCOUNT_ID));
        verify(learningContentApi).incrVisitHeat(COURSE_ID);
    }
}
