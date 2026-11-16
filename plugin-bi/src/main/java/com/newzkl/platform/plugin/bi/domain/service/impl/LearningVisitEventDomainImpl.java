package com.newzkl.platform.plugin.bi.domain.service.impl;

import com.newzkl.platform.base.common.ddd.model.enums.account.AccountEnum;
import com.newzkl.platform.plugin.bi.domain.adapt.api.LearningContentApi;
import com.newzkl.platform.plugin.bi.domain.service.BiEventWriteDomain;
import com.newzkl.platform.plugin.bi.domain.service.LearningVisitEventDomain;
import com.newzkl.platform.plugin.bi.infrastructure.entity.admin.LearningVisitPvDO;
import com.newzkl.platform.plugin.bi.infrastructure.entity.admin.LearningVisitUvDO;
import com.newzkl.platform.plugin.bi.model.enums.BiEventType;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import java.time.LocalDateTime;

/**
 * 学习内容访问事件领域实现(admin 端)
 *
 * <p>一次访问 fan-out 两张宽表: PV 行幂等键 = 事件ID(每次访问一行),
 * UV 行幂等键 = 业务键 内容/账号/统计日(首插成功 = 当日新访客 → 热度累加)</p>
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class LearningVisitEventDomainImpl implements LearningVisitEventDomain {

    private final BiEventWriteDomain eventWriteDomain;

    private final LearningContentApi learningContentApi;

    @Override
    public void onVisit(Long courseId, Long accountId, LocalDateTime visitTime, String eventId) {
        if (courseId == null) {
            log.warn("[BI] 学习访问事件缺内容主键, 跳过: accountId={}, eventId={}", accountId, eventId);
            return;
        }
        LocalDateTime occurredAt = visitTime != null ? visitTime : LocalDateTime.now();
        // PV: 每次访问一行, 事件ID 幂等
        LearningVisitPvDO pv = new LearningVisitPvDO();
        pv.setCourseId(courseId);
        pv.setPvCount(1L);
        eventWriteDomain.write(pv, AccountEnum.Client.ADMIN, null, courseId, BiEventType.LEARNING_VISIT_PV, occurredAt, eventId);
        // UV: 账号×内容×统计日一行, 业务键幂等; 首插成功 = 当日新访客 → 热度累加
        if (accountId == null) {
            log.warn("[BI] 学习访问事件缺访问人账号, UV 跳过(生产端应只投递登录访问): courseId={}, eventId={}", courseId, eventId);
            return;
        }
        String statDate = occurredAt.toLocalDate().toString();
        LearningVisitUvDO uv = new LearningVisitUvDO();
        uv.setCourseId(courseId);
        uv.setAccountId(accountId);
        uv.setStatDate(statDate);
        boolean firstVisitToday = eventWriteDomain.write(uv, AccountEnum.Client.ADMIN, null, courseId,
                BiEventType.LEARNING_VISIT_UV, occurredAt, "visit:" + courseId + ":" + statDate + ":" + accountId);
        if (firstVisitToday) {
            learningContentApi.incrVisitHeat(courseId);
            log.info("[BI] 学习访问 UV 首次命中: courseId={}, accountId={}, statDate={}", courseId, accountId, statDate);
        }
    }
}
