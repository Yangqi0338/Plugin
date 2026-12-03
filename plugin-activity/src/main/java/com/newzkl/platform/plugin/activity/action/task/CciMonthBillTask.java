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
 * <p>每月 1 号凌晨 1 点统计上个结算周期 (自然月) 的个人结算记录并回填账单分红参数;
 * 另注册当月周期刷新只回填账单汇总 (用户账单由下月结算任务生成), 控制台按短间隔调度
 * 实时纠正当月账单汇总 (短时漂移可接受, 结算前为准);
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

    /**
     * 当月账单周期刷新 (只回填账单汇总, 用户账单留给下月 1 号结算任务生成;
     * 与月度结算共用同一把分布式锁互斥, 全量重算幂等, 待结算行才可覆盖)
     */
    @XxlJob("cciActivityMonthBillCurrentRefresh")
    @DistributedLock(key = "'cciActivityMonthBillAdvance'")
    public void refreshCurrent() {
        // 默认刷新当月; 控制台传参 (yyyy-MM) 可刷新指定月
        String billMonth = StrUtil.blankToDefault(XxlJobHelper.getJobParam(), YearMonth.now().toString());
        int count = cciActivityMonthBillDomain.refreshBillSummary(billMonth);
        log.info("CCI活动月账单当月刷新执行完成, billMonth={}, 回填标记: {}", billMonth, count);
    }
}
