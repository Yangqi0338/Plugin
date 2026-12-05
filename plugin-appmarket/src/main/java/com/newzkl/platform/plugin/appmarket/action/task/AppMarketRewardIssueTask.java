package com.newzkl.platform.plugin.appmarket.action.task;

import com.newzkl.platform.base.common.core.redis.aspect.DistributedLock;
import com.newzkl.platform.plugin.appmarket.domain.adapt.repository.AppMarketRewardPlanRepository;
import com.newzkl.platform.plugin.appmarket.domain.service.AppMarketRewardIssueDomain;
import com.newzkl.platform.plugin.appmarket.model.dto.AppMarketRewardPlanDTO;
import com.xxl.job.core.handler.annotation.XxlJob;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;

import java.time.LocalDateTime;
import java.util.List;

/**
 * 应用市场奖励发放兜底任务
 *
 * <p>扫描已到期待发放计划逐笔发放, 单行失败不阻塞其他计划, 失败计划留待下轮重试</p>
 *
 * @author noah
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class AppMarketRewardIssueTask {

    /**
     * 单轮最大处理条数
     */
    private static final int BATCH_SIZE = 200;

    private final AppMarketRewardPlanRepository appMarketRewardPlanRepository;
    private final AppMarketRewardIssueDomain appMarketRewardIssueDomain;

    /**
     * 发放已到期计划
     */
    @XxlJob("appMarketRewardIssueTask")
    @DistributedLock(key = "'appMarketRewardIssueTask'")
    public void issue() {
        List<AppMarketRewardPlanDTO> plans = appMarketRewardPlanRepository.listDue(LocalDateTime.now(), BATCH_SIZE);
        int issued = 0;
        int failed = 0;
        for (AppMarketRewardPlanDTO plan : plans) {
            try {
                if (appMarketRewardIssueDomain.issue(plan)) {
                    issued++;
                }
            } catch (Exception e) {
                failed++;
                log.error("[appmarket][reward] 到期计划发放失败, 留待下轮重试, planId={}, recordNo={}",
                        plan.getId(), plan.getRecordNo(), e);
            }
        }
        log.info("[appmarket][reward] 到期计划发放完成, scanned={}, issued={}, failed={}",
                plans.size(), issued, failed);
    }
}
