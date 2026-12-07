package com.newzkl.platform.plugin.appmarket.action.task;

import com.newzkl.platform.base.common.core.redis.aspect.DistributedLock;
import com.newzkl.platform.plugin.appmarket.domain.adapt.repository.AppMarketDividendBillRepository;
import com.newzkl.platform.plugin.appmarket.domain.service.AppMarketDividendDomain;
import com.newzkl.platform.plugin.appmarket.model.dto.AppMarketDividendBillDTO;
import com.xxl.job.core.handler.annotation.XxlJob;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;

import java.util.List;

/**
 * 应用市场分红发放兜底任务
 *
 * <p>只续发已发起结算但未完成的账单, 不自动发起新的结算; 单账单失败不阻塞其他账单</p>
 *
 * @author noah
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class AppMarketDividendIssueTask {

    /**
     * 单轮最大处理账单数
     */
    private static final int BATCH_SIZE = 200;

    private final AppMarketDividendBillRepository appMarketDividendBillRepository;
    private final AppMarketDividendDomain appMarketDividendDomain;

    /**
     * 续发未完成账单
     */
    @XxlJob("appMarketDividendIssueTask")
    @DistributedLock(key = "'appMarketDividendIssueTask'")
    public void issue() {
        List<AppMarketDividendBillDTO> bills = appMarketDividendBillRepository.listSettleResume(BATCH_SIZE);
        int failed = 0;
        for (AppMarketDividendBillDTO bill : bills) {
            try {
                appMarketDividendDomain.settle(bill.getId(), null);
            } catch (Exception e) {
                failed++;
                log.error("[appmarket][dividend] 账单续发失败, 留待下轮重试, billId={}", bill.getId(), e);
            }
        }
        log.info("[appmarket][dividend] 分红续发任务执行完成, scanned={}, failed={}", bills.size(), failed);
    }
}
