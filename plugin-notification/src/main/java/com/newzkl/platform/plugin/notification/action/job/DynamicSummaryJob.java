package com.newzkl.platform.plugin.notification.action.job;

import com.newzkl.platform.plugin.notification.domain.service.DynamicDomain;
import com.xxl.job.core.handler.annotation.XxlJob;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;

import java.time.LocalDate;

/**
 * 智能可信动态单日汇总
 *
 * <p>每 6 小时按 statSource 聚合当日展示行(标题按隐藏 308 源行), 写/刷新单日汇总行;
 * 跨日尾巴补偿: 0 点后 now() 已是新的一天, 昨日尾段展示行与标题源行由本次补偿聚合;
 * 幂等可重跑, 重复执行以最新重算值覆盖</p>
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
     *
     * <p>先补昨日再聚今日, 昨日无隐藏行时空转无副作用</p>
     */
    @XxlJob("marqueeDynamicSummary")
    public void marqueeDynamicSummary() {
        LocalDate today = LocalDate.now();
        dynamicDomain.summarize(today.minusDays(1));
        dynamicDomain.summarize(today);
        log.info("跑马灯单日汇总完成, date : {}", today);
    }
}
