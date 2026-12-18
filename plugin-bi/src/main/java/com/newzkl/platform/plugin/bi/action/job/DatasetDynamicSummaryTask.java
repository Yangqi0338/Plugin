package com.newzkl.platform.plugin.bi.action.job;

import com.newzkl.platform.base.common.core.redis.aspect.DistributedLock;
import com.newzkl.platform.plugin.bi.domain.service.DatasetStatDomain;
import com.xxl.job.core.handler.annotation.XxlJob;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

/**
 * 数据集动态汇总任务
 *
 * <p>本类只负责调度, 差值汇总细节在领域服务; cron 由调度端配置为每 12 小时一次
 * (如 {@code 0 0 0/12 * * ?})</p>
 */
@Component
@RequiredArgsConstructor
public class DatasetDynamicSummaryTask {

    private final DatasetStatDomain datasetStatDomain;

    @XxlJob("biDatasetDynamicSummary")
    @DistributedLock
    public void summarize() {
        datasetStatDomain.summarizeDynamic();
    }
}
