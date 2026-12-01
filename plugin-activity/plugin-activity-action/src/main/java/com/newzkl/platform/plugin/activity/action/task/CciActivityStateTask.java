package com.newzkl.platform.plugin.activity.action.task;

import com.newzkl.platform.plugin.activity.domain.service.CciActivityDomain;
import com.newzkl.platform.base.common.core.redis.aspect.DistributedLock;
import com.xxl.job.core.handler.annotation.XxlJob;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;

import java.time.LocalDateTime;

/**
 * CCI 分销活动状态推算任务
 *
 * <p>到点未开始的活动置进行中, 已过结束时间的未开始/进行中活动置已结束;
 * C 端可用性另有 usableAt 时间窗判定兜底, 本任务保障管理端列表状态及时</p>
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class CciActivityStateTask {

    private final CciActivityDomain cciActivityDomain;

    /**
     * 推算活动状态
     */
    @XxlJob("cciActivityStateAdvance")
    @DistributedLock(key = "'cciActivityStateAdvance'")
    public void advance() {
        int count = cciActivityDomain.advanceStateByTime(LocalDateTime.now());
        log.info("CCI分销活动状态推算任务执行完成, 流转活动数: {}", count);
    }
}
