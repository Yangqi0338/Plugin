package com.newzkl.platform.plugin.bi.application.task;

import com.newzkl.platform.base.common.core.redis.aspect.DistributedLock;
import com.newzkl.platform.plugin.bi.application.service.DwsDayArchiveService;
import com.newzkl.platform.plugin.bi.infrastructure.entity.BIBaseDO;
import com.newzkl.platform.plugin.bi.infrastructure.entity.admin.OverviewDO;
import com.newzkl.platform.plugin.bi.infrastructure.entity.admin.TradeDO;
import com.newzkl.platform.plugin.bi.infrastructure.entity.channel.ChannelHomeDO;
import com.newzkl.platform.plugin.bi.infrastructure.entity.channel.ChannelTradeTrendDO;
import com.newzkl.platform.plugin.bi.infrastructure.entity.partner.PartnerHomeDO;
import com.newzkl.platform.plugin.bi.infrastructure.entity.admin.GoodsSalesDO;
import com.newzkl.platform.plugin.bi.infrastructure.entity.admin.MarketGoodsSalesDO;
import com.newzkl.platform.plugin.bi.infrastructure.entity.admin.MonthSummaryDO;
import com.newzkl.platform.plugin.bi.infrastructure.entity.supplier.SupplierGoodsSalesDO;
import com.newzkl.platform.plugin.bi.infrastructure.entity.supplier.SupplierHomeDO;
import com.newzkl.platform.plugin.bi.infrastructure.entity.supplier.SupplierSettleTrendDO;
import com.newzkl.platform.plugin.bi.infrastructure.entity.supplier.SupplierTodoDO;
import com.xxl.job.core.handler.annotation.XxlJob;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;

/**
 * BI 日宽表归档任务
 *
 * <p>每日调度(XXL-JOB {@code biDayArchive}, 建议 cron 00:00): 把实时宽表中业务时间早于
 * 当天 00:00 的历史增量搬进日宽表({@code biz_date} = 记录自身 eventTime 的日历日), 并删除
 * 实时表本批次记录; 单表独立事务(在 {@link DwsDayArchiveService} 公开方法上开启),
 * 某张表失败不影响其余表, 且可在下次执行时补偿。</p>
 *
 * <p>本类只负责调度, 不承载事务与归档细节。</p>
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class DwsDayArchiveTask {

    private final DwsDayArchiveService dwsDayArchiveService;

    @XxlJob("biDayArchive")
    @DistributedLock
    public void archive() {
        LocalDateTime cutoff = LocalDate.now().atStartOfDay();
        for (Class<? extends BIBaseDO> entityClass : WIDE_TABLES) {
            try {
                dwsDayArchiveService.archiveOneTable(entityClass, cutoff);
                log.info("[BI] 归档完成: {}", entityClass.getSimpleName());
            } catch (Exception e) {
                log.error("[BI] 归档失败: {}", entityClass.getSimpleName(), e);
            }
        }
    }

    /** 全部 BI 宽表逻辑实体, 与物理表建表清单保持一致 */
    private static final List<Class<? extends BIBaseDO>> WIDE_TABLES = List.of(
            OverviewDO.class,
            TradeDO.class,
            MonthSummaryDO.class,
            SupplierHomeDO.class,
            SupplierSettleTrendDO.class,
            SupplierTodoDO.class,
            SupplierGoodsSalesDO.class,
            GoodsSalesDO.class,
            MarketGoodsSalesDO.class,
            ChannelHomeDO.class,
            ChannelTradeTrendDO.class,
            PartnerHomeDO.class
    );

    /** 返回归档实体清单 */
    public static List<Class<? extends BIBaseDO>> wideTables() {
        return WIDE_TABLES;
    }
}
