package com.newzkl.platform.plugin.activity.action.task;

import com.newzkl.platform.base.common.core.redis.aspect.DistributedLock;
import com.newzkl.platform.plugin.activity.domain.service.CciActivityMonthBillDomain;
import com.xxl.job.core.context.XxlJobHelper;
import com.xxl.job.core.handler.annotation.XxlJob;
import cn.hutool.core.util.StrUtil;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;

import java.time.YearMonth;

/**
 * CCI 活动月账单月度任务
 *
 * <p>每月 1 号凌晨 1 点统计上个结算周期 (自然月) 的个人结算记录并回填账单分红参数
 * (汇总列全量重算, 纠正实时累加竞态误差, 销售总业绩/预结算分红快照随此回填);
 * 已结算账单整周期跳过, XXL-Job 控制台可传参数 (yyyy-MM) 手动重跑指定月</p>
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class CciMonthBillTask {

    private final CciActivityMonthBillDomain cciActivityMonthBillDomain;

    /**
     * 月度结算推进
     */
    @XxlJob("cciActivityMonthBillAdvance")
    @DistributedLock(key = "'cciActivityMonthBillAdvance'")
    public void advance() {
        // 默认统计上个结算周期 (自然月); 控制台传参 (yyyy-MM) 可手动重跑指定月
        String billMonth = StrUtil.blankToDefault(XxlJobHelper.getJobParam(),
                YearMonth.now().minusMonths(1).toString());
        int count = cciActivityMonthBillDomain.advanceMonthBill(billMonth);
        log.info("CCI活动月账单月度任务执行完成, billMonth={}, 个人结算行数: {}", billMonth, count);
    }
}
