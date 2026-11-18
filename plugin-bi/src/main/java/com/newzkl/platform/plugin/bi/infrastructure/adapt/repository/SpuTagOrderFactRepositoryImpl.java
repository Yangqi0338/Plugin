package com.newzkl.platform.plugin.bi.infrastructure.adapt.repository;

import com.baomidou.mybatisplus.core.toolkit.IdWorker;
import com.newzkl.platform.base.common.core.utils.common.TransferUtils;
import com.newzkl.platform.plugin.bi.domain.adapt.repository.SpuTagOrderFactRepository;
import com.newzkl.platform.plugin.bi.infrastructure.dao.tag.SpuTagOrderFactDAO;
import com.newzkl.platform.plugin.bi.infrastructure.entity.tag.SpuTagOrderFactDO;
import com.newzkl.platform.plugin.bi.model.dto.tag.SpuTagMetricRow;
import com.newzkl.platform.plugin.bi.model.dto.tag.SpuTagOrderFactDTO;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Repository;

import java.time.LocalDate;
import java.util.List;

/**
 * SPU 统计标的事实仓储实现
 */
@Repository
@RequiredArgsConstructor
public class SpuTagOrderFactRepositoryImpl implements SpuTagOrderFactRepository {
    private final SpuTagOrderFactDAO factDAO;

    @Override
    public void insertIgnore(SpuTagOrderFactDTO fact) {
        SpuTagOrderFactDO row = TransferUtils.transfer(fact, SpuTagOrderFactDO.class);
        row.setId(IdWorker.getId());
        factDAO.insertIgnore(row);
    }

    @Override
    public void addRefundedCount(Long orderId, Long spuId, int count) {
        factDAO.addRefundedCount(orderId, spuId, count);
    }

    @Override
    public void updateAfterSale(Long orderId, Long spuId, int status, LocalDate afterSaleDate) {
        factDAO.updateAfterSale(orderId, spuId, status, afterSaleDate);
    }

    @Override
    public List<SpuTagMetricRow> aggregate(LocalDate start, LocalDate end) {
        return factDAO.aggregate(start, end);
    }
}
