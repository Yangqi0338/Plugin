package com.newzkl.platform.plugin.notification.dynamic.infrastructure.adapt.repository;

import com.newzkl.platform.plugin.notification.dynamic.domain.adapt.repository.DynamicRepository;
import com.newzkl.platform.plugin.notification.dynamic.infrastructure.dao.DynamicDAO;
import com.newzkl.platform.plugin.notification.dynamic.infrastructure.entity.DynamicDO;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.dao.DuplicateKeyException;
import org.springframework.stereotype.Repository;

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
    public boolean insertIgnoreDuplicate(DynamicDO dynamicDO) {
        try {
            return dynamicDAO.insert(dynamicDO) > 0;
        } catch (DuplicateKeyException e) {
            // 唯一键 (event_type, biz_no, biz_time) 冲突 = 重复事件幂等跳过
            log.info("动态重复写入跳过, eventType : {}, bizNo : {}, bizTime : {}",
                    dynamicDO.getEventType(), dynamicDO.getBizNo(), dynamicDO.getBizTime());
            return false;
        }
    }

    @Override
    public List<DynamicDO> listLatest(int limit) {
        return dynamicDAO.listLatest(limit);
    }

    @Override
    public List<DynamicDO> listRawByTypeAndDate(Integer typeCode, String eventDate) {
        return dynamicDAO.listInvisibleRaw(typeCode, eventDate);
    }

    @Override
    public DynamicDO findSummary(Integer typeCode, String eventDate) {
        return dynamicDAO.getSummary(typeCode, eventDate);
    }

    @Override
    public void updateSummaryMetric(Long id, Long metricValue) {
        dynamicDAO.updateMetricValue(id, metricValue);
    }
}
