package com.newzkl.platform.plugin.bi.domain.service.impl;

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
    public void write(BIBaseDO entity, AccountEnum.Client client, Long userId, BiEventType eventType,
                      LocalDateTime occurredAt) {
        fillBase(entity, client, userId, eventType, occurredAt);

        LocalDate businessDate = entity.getEventTime().toLocalDate();
        LocalDate today = LocalDate.now();
        if (businessDate.equals(today)) {
            // 当天业务: 写实时宽表(供看板实时口径)
            realtimeRepo.insert(entity);
        } else if (businessDate.isBefore(today)) {
            // 迟到业务: 直接写对应业务日的日宽表, 不改写当天实时口径
            dayRepo.insert(entity, businessDate);
            log.info("[BI] 历史事件写入日表: table={}, client={}, businessDate={}, userId={}",
                    entity.getClass().getSimpleName(), client, businessDate, userId);
        } else {
            // 未来时间: 可能为服务器时钟不一致, 记录告警后仍写入实时宽表
            realtimeRepo.insert(entity);
            log.warn("[BI] 事件 eventTime 为未来时间(可能时钟不一致), 仍写入实时宽表: table={}, client={}, "
                            + "eventTime={}, userId={}, eventType={}",
                    entity.getClass().getSimpleName(), client, entity.getEventTime(), userId, eventType);
        }
    }

    /**
     * 公共字段填充
     *
     * @param occurredAt 业务真实发生时间; 为 null 时退化为消费时间并告警
     */
    private void fillBase(BIBaseDO entity, AccountEnum.Client client, Long userId, BiEventType eventType,
                          LocalDateTime occurredAt) {
        entity.setClient(client);
        entity.setUserId(userId);
        entity.setEventType(eventType);
        if (occurredAt == null) {
            log.warn("[BI] 事件未携带业务发生时间(occurredAt), 退化使用消费时间: client={}, userId={}, eventType={}",
                    client, userId, eventType);
            entity.setEventTime(LocalDateTime.now());
        } else {
            entity.setEventTime(occurredAt);
        }
    }
}
