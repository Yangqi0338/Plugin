package com.newzkl.platform.plugin.appmarket.action.task;

import cn.hutool.core.util.StrUtil;
import com.newzkl.platform.base.common.core.redis.aspect.DistributedLock;
import com.newzkl.platform.plugin.appmarket.domain.service.AppMarketDividendDomain;
import com.newzkl.platform.plugin.appmarket.model.enums.AppMarketEnum;
import com.xxl.job.core.context.XxlJobHelper;
import com.xxl.job.core.handler.annotation.XxlJob;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;

import java.time.YearMonth;

/**
 * 应用市场月度分红账单任务
 *
 * <p>月初生成上月的预结算账单, 只生成不结算; 单个应用类型失败不阻塞其他类型,
 * XXL-Job 控制台可传参数 (yyyy-MM) 手动重跑指定月</p>
 *
 * @author noah
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class AppMarketDividendBillTask {

    private final AppMarketDividendDomain appMarketDividendDomain;

    /**
     * 生成月度分红预结算账单
     */
    @XxlJob("appMarketDividendBillTask")
    @DistributedLock(key = "'appMarketDividendBillTask'")
    public void generate() {
        String billMonth = StrUtil.blankToDefault(XxlJobHelper.getJobParam(),
                YearMonth.now().minusMonths(1).toString());
        for (AppMarketEnum.AppType appType : AppMarketEnum.AppType.values()) {
            try {
                appMarketDividendDomain.generate(appType, billMonth);
            } catch (Exception e) {
                log.error("[appmarket][dividend] 月度账单生成失败, appType={}, billMonth={}", appType, billMonth, e);
            }
        }
        log.info("[appmarket][dividend] 月度账单任务执行完成, billMonth={}", billMonth);
    }
}
