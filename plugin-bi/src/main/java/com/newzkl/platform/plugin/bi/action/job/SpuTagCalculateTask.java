package com.newzkl.platform.plugin.bi.action.job;

import com.newzkl.platform.base.common.core.redis.aspect.DistributedLock;
import com.newzkl.platform.plugin.bi.application.service.SpuTagCalculateService;
import com.xxl.job.core.handler.annotation.XxlJob;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

/**
 * 统计标签每日任务
 *
 * <p>本类只负责调度; 计算或读取失败时异常上抛, 由调度端记录并告警, 本轮不写入也不删除已有标签</p>
 */
@Component
@RequiredArgsConstructor
public class SpuTagCalculateTask {
    private final SpuTagCalculateService spuTagCalculateService;

    @XxlJob("biSpuTagCalculate")
    @DistributedLock
    public void calculate() {
        spuTagCalculateService.calculate();
    }
}
