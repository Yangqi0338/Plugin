package com.newzkl.platform.plugin.activity.domain.service.impl;

import com.newzkl.platform.plugin.activity.model.dto.CciActivityAggregateDTO;
import com.newzkl.platform.plugin.activity.model.dto.CciActivityDTO;
import com.newzkl.platform.base.common.ddd.model.enums.market.CciActivityEnum;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.time.LocalDateTime;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * CciActivityDomainImpl 活动可用性判定矩阵
 *
 * <p>usableAt 为纯函数, 构造聚合入参直接驱动, 不触仓储/缓存</p>
 *
 * @author noah
 */
@DisplayName("CCI 活动可用性判定 usableAt")
class CciActivityDomainImplTest {

    private final CciActivityDomainImpl domain = new CciActivityDomainImpl(null, null, null, code -> null);

    private static final LocalDateTime NOW = LocalDateTime.of(2026, 11, 25, 12, 0, 0);

    private CciActivityAggregateDTO aggregate(CciActivityEnum.State state, LocalDateTime start, LocalDateTime end) {
        CciActivityDTO activity = new CciActivityDTO();
        activity.setState(state);
        activity.setStartTime(start);
        activity.setEndTime(end);
        CciActivityAggregateDTO aggregate = new CciActivityAggregateDTO();
        aggregate.setActivity(activity);
        return aggregate;
    }

    @Test
    @DisplayName("聚合缺失判不可用")
    void usableAt_nullAggregate_false() {
        assertFalse(domain.usableAt(null, NOW));
        assertFalse(domain.usableAt(new CciActivityAggregateDTO(), NOW));
    }

    @Test
    @DisplayName("非运行态状态判不可用")
    void usableAt_notRunningState_false() {
        LocalDateTime start = NOW.minusHours(1);
        LocalDateTime end = NOW.plusHours(1);
        assertFalse(domain.usableAt(aggregate(CciActivityEnum.State.PAUSED, start, end), NOW));
        assertFalse(domain.usableAt(aggregate(CciActivityEnum.State.ENDED, start, end), NOW));
        assertFalse(domain.usableAt(aggregate(CciActivityEnum.State.INVALID, start, end), NOW));
    }

    @Test
    @DisplayName("进行中且在时间窗内判可用")
    void usableAt_runningInWindow_true() {
        LocalDateTime start = NOW.minusHours(1);
        LocalDateTime end = NOW.plusHours(1);
        assertTrue(domain.usableAt(aggregate(CciActivityEnum.State.RUNNING, start, end), NOW));
        // 未开始状态但已到开始时间, 同样判可用
        assertTrue(domain.usableAt(aggregate(CciActivityEnum.State.NOT_START, start, end), NOW));
    }

    @Test
    @DisplayName("未开始状态且未到开始时间判不可用")
    void usableAt_notStartBeforeStartTime_false() {
        LocalDateTime start = NOW.plusHours(1);
        LocalDateTime end = NOW.plusHours(2);
        assertFalse(domain.usableAt(aggregate(CciActivityEnum.State.NOT_START, start, end), NOW));
        assertFalse(domain.usableAt(aggregate(CciActivityEnum.State.RUNNING, start, end), NOW));
    }

    @Test
    @DisplayName("边界时点: 开始时刻可用, 结束时刻可用, 越过结束时刻不可用")
    void usableAt_boundary() {
        LocalDateTime start = NOW;
        LocalDateTime end = NOW.plusHours(1);
        assertTrue(domain.usableAt(aggregate(CciActivityEnum.State.RUNNING, start, end), NOW));
        assertTrue(domain.usableAt(aggregate(CciActivityEnum.State.RUNNING, start.minusHours(1), end), NOW));
        assertFalse(domain.usableAt(aggregate(CciActivityEnum.State.RUNNING, start.minusHours(2), NOW.minusSeconds(1)), NOW));
    }

    @Test
    @DisplayName("不限制开始或结束时间时仅按状态判定")
    void usableAt_noTimeLimit_stateOnly() {
        assertTrue(domain.usableAt(aggregate(CciActivityEnum.State.RUNNING, null, null), NOW));
        assertTrue(domain.usableAt(aggregate(CciActivityEnum.State.RUNNING, null, NOW.plusDays(1)), NOW));
        assertTrue(domain.usableAt(aggregate(CciActivityEnum.State.RUNNING, NOW.minusDays(1), null), NOW));
        assertFalse(domain.usableAt(aggregate(CciActivityEnum.State.NOT_START, null, null), NOW));
    }
}
