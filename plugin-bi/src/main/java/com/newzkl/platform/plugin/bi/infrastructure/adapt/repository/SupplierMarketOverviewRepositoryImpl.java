package com.newzkl.platform.plugin.bi.infrastructure.adapt.repository;

import com.newzkl.platform.base.common.ddd.model.enums.goods.GoodsRelationEnum.GoodsRelation;
import com.newzkl.platform.base.common.ddd.model.enums.goods.StoreGoodsEnum;
import com.newzkl.platform.plugin.bi.domain.repository.SupplierMarketOverviewRepository;
import com.newzkl.platform.plugin.bi.infrastructure.dao.SupplierMarketOverviewDAO;
import com.newzkl.platform.plugin.bi.model.dto.SupplierMarketMetrics;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Repository;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;

/**
 * 供应商市场总览仓储适配器
 */
@Repository
@RequiredArgsConstructor
public class SupplierMarketOverviewRepositoryImpl implements SupplierMarketOverviewRepository {

    private final SupplierMarketOverviewDAO dao;

    @Override
    public List<String> marketNames(Long supplierId) {
        return dao.marketNames(supplierId, GoodsRelation.MARKET_SUPPLIER.getCode());
    }

    @Override
    public SupplierMarketMetrics metrics(Long supplierId, LocalDate today) {
        return dao.metrics(supplierId, GoodsRelation.MARKET_SUPPLIER.getCode(), GoodsRelation.MARKET_GOODS.getCode(),
                StoreGoodsEnum.Type.SPU.getCode(), StoreGoodsEnum.State.LISTED.getCode(),
                today.atStartOfDay(), today.plusDays(1).atStartOfDay());
    }

    @Override
    public void recordListing(Long storeGoodsId, LocalDateTime listedAt) {
        dao.recordListing(storeGoodsId, listedAt);
    }
}
