package com.newzkl.platform.plugin.bi.application.task;

import com.newzkl.platform.base.common.core.redis.aspect.DistributedLock;
import com.newzkl.platform.plugin.bi.application.service.DwsDayArchiveService;
import com.newzkl.platform.plugin.bi.infrastructure.entity.BIBaseDO;
import com.newzkl.platform.plugin.bi.infrastructure.entity.admin.CorrelationDO;
import com.newzkl.platform.plugin.bi.infrastructure.entity.admin.GoodsCategoryDO;
import com.newzkl.platform.plugin.bi.infrastructure.entity.admin.GoodsRankDO;
import com.newzkl.platform.plugin.bi.infrastructure.entity.admin.GoodsStatusDO;
import com.newzkl.platform.plugin.bi.infrastructure.entity.admin.GoodsSummaryDO;
import com.newzkl.platform.plugin.bi.infrastructure.entity.admin.MemberLevelDO;
import com.newzkl.platform.plugin.bi.infrastructure.entity.admin.MemberSummaryDO;
import com.newzkl.platform.plugin.bi.infrastructure.entity.admin.OverviewDO;
import com.newzkl.platform.plugin.bi.infrastructure.entity.admin.PaymentSummaryDO;
import com.newzkl.platform.plugin.bi.infrastructure.entity.admin.RevenueDO;
import com.newzkl.platform.plugin.bi.infrastructure.entity.admin.StoreRankDO;
import com.newzkl.platform.plugin.bi.infrastructure.entity.admin.SupplierSummaryDO;
import com.newzkl.platform.plugin.bi.infrastructure.entity.admin.TodoDO;
import com.newzkl.platform.plugin.bi.infrastructure.entity.admin.TradeDO;
import com.newzkl.platform.plugin.bi.infrastructure.entity.channel.ChannelHomeDO;
import com.newzkl.platform.plugin.bi.infrastructure.entity.channel.ChannelWeekTradeDO;
import com.newzkl.platform.plugin.bi.infrastructure.entity.partner.PartnerHomeDO;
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

    /** 全部 admin 宽表实体(实时/日共享结构) */
    private static final List<Class<? extends BIBaseDO>> WIDE_TABLES = List.of(
            OverviewDO.class,
            TradeDO.class,
            TodoDO.class,
            RevenueDO.class,
            GoodsSummaryDO.class,
            GoodsStatusDO.class,
            GoodsCategoryDO.class,
            MemberSummaryDO.class,
            MemberLevelDO.class,
            SupplierSummaryDO.class,
            PaymentSummaryDO.class,
            GoodsRankDO.class,
            StoreRankDO.class,
            CorrelationDO.class,
            SupplierHomeDO.class,
            SupplierSettleTrendDO.class,
            SupplierTodoDO.class,
            SupplierGoodsSalesDO.class,
            ChannelHomeDO.class,
            ChannelWeekTradeDO.class,
            PartnerHomeDO.class
    );
}
