package com.newzkl.platform.plugin.bi.application.service.impl;

import com.newzkl.platform.plugin.bi.application.service.DwsDayArchiveService;
import com.newzkl.platform.plugin.bi.domain.adapt.repository.StatDayRepository;
import com.newzkl.platform.plugin.bi.domain.adapt.repository.StatRealtimeRepository;
import com.newzkl.platform.plugin.bi.infrastructure.entity.BIBaseDO;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

/**
 * BI 日宽表归档服务实现
 *
 * <p>单表归档: 按 {@code eventTime < cutoff} 分批查询实时宽表 → 逐条按自身 {@code eventTime}
 * 的日历日写入日表 → 按本批次主键精确删除实时记录。整张表在一个事务内完成, 中途失败整体回滚,
 * 因此重跑不会重复归档(已成功的表实时行已删除, 不会再被选出)。</p>
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class DwsDayArchiveServiceImpl implements DwsDayArchiveService {

    /** 单批处理条数 */
    private static final int BATCH_SIZE = 500;

    private final StatRealtimeRepository realtimeRepo;
    private final StatDayRepository dayRepo;

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void archiveOneTable(Class<? extends BIBaseDO> entityClass, LocalDateTime cutoff) {
        int archivedRows = 0;
        // 事务内自身 DELETE 对后续 SELECT 可见, 且 MyBatis 本地缓存在写操作后自动清空, 循环可正常收敛
        while (true) {
            List<BIBaseDO> batch = realtimeRepo.selectByEventTimeBefore(entityClass, cutoff, BATCH_SIZE);
            if (batch.isEmpty()) {
                break;
            }
            List<Long> archivedIds = new ArrayList<>(batch.size());
            for (BIBaseDO entity : batch) {
                // 业务日期取记录自身 eventTime 的日历日: 跨零点/延迟消费的迟到数据落到其真实业务日
                LocalDate businessDate = entity.getEventTime().toLocalDate();
                dayRepo.insert(entity, businessDate);
                archivedIds.add(entity.getId());
            }
            // 日表写入成功后, 仅删除本批次已归档记录(不触碰并发写入的当天数据)
            realtimeRepo.deleteByIds(entityClass, archivedIds);
            archivedRows += archivedIds.size();
        }
        if (archivedRows > 0) {
            log.info("[BI] 归档完成: {} 行数={}, cutoff={}", entityClass.getSimpleName(), archivedRows, cutoff);
        }
    }
}
