package com.newzkl.platform.plugin.bi.action.job;

import com.newzkl.platform.base.common.core.redis.aspect.DistributedLock;
import com.newzkl.platform.plugin.bi.application.service.DwsDayArchiveService;
import com.newzkl.platform.plugin.bi.infrastructure.entity.BIBaseDO;
import com.newzkl.platform.plugin.bi.infrastructure.entity.admin.OverviewDO;
import com.newzkl.platform.plugin.bi.infrastructure.entity.admin.AiOverviewDO;
import com.newzkl.platform.plugin.bi.infrastructure.entity.admin.BlockchainOverviewDO;
import com.newzkl.platform.plugin.bi.infrastructure.entity.admin.EvidenceTypeDO;
import com.newzkl.platform.plugin.bi.infrastructure.entity.admin.EvidenceVerifyDO;
import com.newzkl.platform.plugin.bi.infrastructure.entity.admin.ParticipantTypeDO;
import com.newzkl.platform.plugin.bi.infrastructure.entity.admin.TradeDO;
import com.newzkl.platform.plugin.bi.infrastructure.entity.channel.ChannelDatasetDO;
import com.newzkl.platform.plugin.bi.infrastructure.entity.channel.ChannelHomeDO;
import com.newzkl.platform.plugin.bi.infrastructure.entity.channel.ChannelTradeTrendDO;
import com.newzkl.platform.plugin.bi.infrastructure.entity.channel.StoreFlowDO;
import com.newzkl.platform.plugin.bi.infrastructure.entity.partner.PartnerHomeDO;
import com.newzkl.platform.plugin.bi.infrastructure.entity.admin.GoodsSalesDO;
import com.newzkl.platform.plugin.bi.infrastructure.entity.admin.MarketGoodsSalesDO;
import com.newzkl.platform.plugin.bi.infrastructure.entity.admin.MonthSummaryDO;
import com.newzkl.platform.plugin.bi.infrastructure.entity.admin.LearningVisitPvDO;
import com.newzkl.platform.plugin.bi.infrastructure.entity.admin.LearningVisitUvDO;
import com.newzkl.platform.plugin.bi.infrastructure.entity.admin.StoreGoodsSalesDO;
import com.newzkl.platform.plugin.bi.infrastructure.entity.supplier.SettlementDO;
import com.newzkl.platform.plugin.bi.infrastructure.entity.supplier.UvDO;
import com.newzkl.platform.plugin.bi.infrastructure.entity.supplier.VideoMaterialDO;
import com.newzkl.platform.plugin.bi.infrastructure.entity.supplier.SupplierEvidenceOverviewDO;
import com.newzkl.platform.plugin.bi.infrastructure.entity.supplier.SupplierEvidenceTypeDO;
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
            com.newzkl.platform.plugin.bi.infrastructure.entity.supplier.TradeDO.class,
            com.newzkl.platform.plugin.bi.infrastructure.entity.supplier.GoodsSalesDO.class,
            SettlementDO.class,
            UvDO.class,
            VideoMaterialDO.class,
            GoodsSalesDO.class,
            MarketGoodsSalesDO.class,
            StoreGoodsSalesDO.class,
            ChannelHomeDO.class,
            ChannelTradeTrendDO.class,
            PartnerHomeDO.class,
            AiOverviewDO.class,
            BlockchainOverviewDO.class,
            EvidenceTypeDO.class,
            EvidenceVerifyDO.class,
            ParticipantTypeDO.class,
            SupplierEvidenceOverviewDO.class,
            SupplierEvidenceTypeDO.class,
            LearningVisitPvDO.class,
            LearningVisitUvDO.class,
            ChannelDatasetDO.class,
            StoreFlowDO.class
    );

    /** 返回归档实体清单 */
    public static List<Class<? extends BIBaseDO>> wideTables() {
        return WIDE_TABLES;
    }
}
