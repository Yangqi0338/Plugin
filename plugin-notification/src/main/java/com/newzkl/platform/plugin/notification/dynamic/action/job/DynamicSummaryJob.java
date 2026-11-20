package com.newzkl.platform.plugin.notification.dynamic.action.job;

import com.newzkl.platform.plugin.notification.dynamic.domain.service.DynamicDomain;
import com.xxl.job.core.handler.annotation.XxlJob;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;

import java.time.LocalDate;

/**
 * 智能可信动态单日汇总
 *
 * <p>每 6 小时聚合当日统计类隐藏原始行, 写/刷新单日汇总行;
 * 幂等可重跑, 指标只涨不降</p>
 *
 * @author noah
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class DynamicSummaryJob {

    private final DynamicDomain dynamicDomain;

    /**
     * 聚合当日动态汇总
     */
    @XxlJob("marqueeDynamicSummary")
    public void marqueeDynamicSummary() {
        dynamicDomain.summarize(LocalDate.now());
        log.info("跑马灯单日汇总完成, date : {}", LocalDate.now());
    }
}
