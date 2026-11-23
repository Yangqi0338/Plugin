package com.newzkl.platform.plugin.notification.infrastructure.adapt.repository;

import com.newzkl.platform.plugin.notification.domain.adapt.repository.DynamicRepository;
import com.newzkl.platform.plugin.notification.infrastructure.dao.DynamicDAO;
import com.newzkl.platform.plugin.notification.infrastructure.entity.DynamicDO;
import com.newzkl.platform.plugin.notification.model.enums.DynamicEnum;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.dao.DuplicateKeyException;
import org.springframework.stereotype.Repository;

import java.util.Collection;
import java.util.List;

/**
 * 智能可信动态仓储实现
 *
 * @author noah
 */
@Slf4j
@Repository
@RequiredArgsConstructor
public class DynamicRepositoryImpl implements DynamicRepository {

    private final DynamicDAO dynamicDAO;

    @Override
    public void insertIgnoreDuplicate(DynamicDO dynamicDO) {
        try {
            dynamicDAO.insert(dynamicDO);
        } catch (DuplicateKeyException e) {
            // 唯一键 (event_type, biz_no, biz_time) 冲突 = 重复事件幂等跳过
            log.info("动态重复写入跳过, eventType : {}, bizNo : {}, bizTime : {}",
                    dynamicDO.getEventType(), dynamicDO.getBizNo(), dynamicDO.getBizTime());
        }
    }

    @Override
    public List<DynamicDO> listLatest(int limit, Collection<Integer> typeCodes) {
        return dynamicDAO.listLatest(limit, typeCodes);
    }

    @Override
    public List<DynamicDO> listRawByTypeAndDate(DynamicEnum.Type type, String eventDate) {
        return dynamicDAO.listInvisibleRaw(type, eventDate);
    }

    @Override
    public DynamicDO findSummary(DynamicEnum.Type type, String eventDate) {
        return dynamicDAO.getSummary(type, eventDate);
    }

    @Override
    public void updateSummaryMetric(Long id, Long metricValue) {
        dynamicDAO.updateMetricValue(id, metricValue);
    }
}
