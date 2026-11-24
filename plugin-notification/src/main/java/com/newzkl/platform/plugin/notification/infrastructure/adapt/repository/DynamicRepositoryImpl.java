package com.newzkl.platform.plugin.notification.infrastructure.adapt.repository;

import com.baomidou.mybatisplus.core.toolkit.IdWorker;
import com.newzkl.platform.plugin.notification.domain.adapt.repository.DynamicRepository;
import com.newzkl.platform.plugin.notification.infrastructure.dao.DynamicDAO;
import com.newzkl.platform.plugin.notification.infrastructure.entity.DynamicDO;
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
            log.info("动态重复写入跳过, eventType : {}, bizNo : {}, bizTime : {}",
                    dynamicDO.getEventType(), dynamicDO.getBizNo(), dynamicDO.getBizTime());
        }
    }

    @Override
    public List<DynamicDO> listLatest(int limit, Collection<Integer> typeCodes) {
        return dynamicDAO.listLatest(limit, typeCodes);
    }

    @Override
    public long countVisibleRaw(Collection<Integer> typeCodes, String eventDate) {
        return dynamicDAO.countVisibleRaw(typeCodes, eventDate);
    }

    @Override
    public long countDistinctBizNo(Collection<Integer> typeCodes, String eventDate) {
        return dynamicDAO.countDistinctBizNo(typeCodes, eventDate);
    }

    @Override
    public Long maxMetricValue(Collection<Integer> typeCodes, String eventDate) {
        return dynamicDAO.maxMetricValue(typeCodes, eventDate);
    }

    @Override
    public long sumTaskCount(Collection<Integer> typeCodes, Integer videoTypeCode, String eventDate) {
        return dynamicDAO.sumTaskCount(typeCodes, videoTypeCode, eventDate);
    }

    @Override
    public void upsertSummary(DynamicDO summaryRow) {
        summaryRow.setId(IdWorker.getId());
        dynamicDAO.upsertSummary(summaryRow);
    }
}
