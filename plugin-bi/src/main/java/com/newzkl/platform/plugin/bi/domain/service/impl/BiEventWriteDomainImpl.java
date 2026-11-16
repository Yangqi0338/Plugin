package com.newzkl.platform.plugin.bi.domain.service.impl;

import cn.hutool.core.util.StrUtil;
import com.newzkl.platform.base.common.ddd.model.enums.account.AccountEnum;
import com.newzkl.platform.plugin.bi.domain.adapt.repository.StatDayRepository;
import com.newzkl.platform.plugin.bi.domain.adapt.repository.StatRealtimeRepository;
import com.newzkl.platform.plugin.bi.domain.service.BiEventWriteDomain;
import com.newzkl.platform.plugin.bi.infrastructure.entity.BIBaseDO;
import com.newzkl.platform.plugin.bi.model.enums.BiEventType;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import java.time.LocalDate;
import java.time.LocalDateTime;

/**
 * BI 宽表写入领域服务实现
 *
 * <p>业务日路由与公共字段填充的唯一实现处: admin/supplier 等各 client 事件领域服务注入复用</p>
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class BiEventWriteDomainImpl implements BiEventWriteDomain {

    private final StatRealtimeRepository realtimeRepo;
    private final StatDayRepository dayRepo;

    @Override
    public boolean write(BIBaseDO entity, AccountEnum.Client client, Long userId, Long factId, BiEventType eventType,
                         LocalDateTime occurredAt, String eventId) {
        // 事件ID 是数据库级幂等键: 缺失时不写(否则重投递必然重复累加 delta, 且事后无法补救)
        if (StrUtil.isBlank(eventId)) {
            log.warn("[BI] 事件缺少事件ID(eventId), 拒绝写入以避免无法幂等: table={}, client={}, userId={}, eventType={}",
                    entity.getClass().getSimpleName(), client, userId, eventType);
            return false;
        }
        fillBase(entity, client, userId, factId, eventType, occurredAt);
        entity.setEventId(eventId);

        LocalDate businessDate = entity.getEventTime().toLocalDate();
        LocalDate today = LocalDate.now();
        if (businessDate.equals(today)) {
            // 当天业务: 写实时宽表(供看板实时口径)
            return insertRealtime(entity);
        } else if (businessDate.isBefore(today)) {
            // 迟到业务: 直接写对应业务日的日宽表, 不改写当天实时口径
            if (insertDay(entity, businessDate)) {
                log.info("[BI] 历史事件写入日表: table={}, client={}, businessDate={}, userId={}",
                        entity.getClass().getSimpleName(), client, businessDate, userId);
                return true;
            }
            return false;
        } else {
            // 未来时间: 可能为服务器时钟不一致, 记录告警后仍写入实时宽表
            boolean inserted = insertRealtime(entity);
            log.warn("[BI] 事件 eventTime 为未来时间(可能时钟不一致), 仍写入实时宽表: table={}, client={}, "
                            + "eventTime={}, userId={}, eventType={}",
                    entity.getClass().getSimpleName(), client, entity.getEventTime(), userId, eventType);
            return inserted;
        }
    }

    /**
     * 实时宽表写入; 影响行数为 0 表示唯一键命中(同一事件已入库)
     *
     * @return 是否真正写入
     */
    private boolean insertRealtime(BIBaseDO entity) {
        if (realtimeRepo.insert(entity) == 0) {
            logIdempotentSkip(entity);
            return false;
        }
        return true;
    }

    /**
     * 日宽表写入(迟到数据)
     *
     * @return 是否真正写入; false = 同一事件已写入(幂等命中)
     */
    private boolean insertDay(BIBaseDO entity, LocalDate businessDate) {
        if (dayRepo.insert(entity, businessDate) == 0) {
            logIdempotentSkip(entity);
            return false;
        }
        return true;
    }

    /**
     * 幂等命中告警: 同一事件重复投递, 插入被唯一键挡下(数据未被重复累加, 属预期行为)
     *
     * <p>只有唯一键冲突会被仓储判为 0 行; 其他行级错误由仓储原样抛出, 不会走到这里</p>
     */
    private void logIdempotentSkip(BIBaseDO entity) {
        log.warn("[BI] 幂等跳过(同一事件已入库, event_id 唯一键命中): table={}, eventId={}, userId={}, eventType={}",
                entity.getClass().getSimpleName(), entity.getEventId(), entity.getUserId(), entity.getEventType());
    }

    /**
     * 公共字段填充
     *
     * @param factId     事实单据主键; 为 null 时告警(聚合投影类事件属预期)但继续写入
     * @param occurredAt 业务真实发生时间; 为 null 时退化为消费时间并告警
     */
    private void fillBase(BIBaseDO entity, AccountEnum.Client client, Long userId, Long factId,
                          BiEventType eventType, LocalDateTime occurredAt) {
        entity.setClient(client);
        entity.setUserId(userId);
        entity.setFactId(factId);
        entity.setEventType(eventType);
        if (factId == null) {
            log.warn("[BI] 事件未携带事实单据主键(factId), 明细追溯不可用(聚合投影类事件属预期): "
                            + "table={}, client={}, userId={}, eventType={}",
                    entity.getClass().getSimpleName(), client, userId, eventType);
        }
        if (occurredAt == null) {
            log.warn("[BI] 事件未携带业务发生时间(occurredAt), 退化使用消费时间: client={}, userId={}, eventType={}",
                    client, userId, eventType);
            entity.setEventTime(LocalDateTime.now());
        } else {
            entity.setEventTime(occurredAt);
        }
    }
}
