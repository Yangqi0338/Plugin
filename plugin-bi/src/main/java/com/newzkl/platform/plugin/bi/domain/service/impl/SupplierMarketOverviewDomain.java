package com.newzkl.platform.plugin.bi.domain.service.impl;

import com.newzkl.platform.plugin.bi.domain.repository.SupplierMarketOverviewRepository;
import com.newzkl.platform.plugin.bi.model.dto.SupplierMarketMetrics;
import com.newzkl.platform.plugin.bi.model.res.supplier.SupplierMarketOverviewRes;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;

/**
 * 汇总当前供应商已绑定市场的商品及渠道选品
 */
@Service
@RequiredArgsConstructor
public class SupplierMarketOverviewDomain {

    private final SupplierMarketOverviewRepository repository;

    /**
     * 查询供应商市场商品总览
     *
     * @param supplierId 供应商账号 ID
     * @param today 统计所属业务日期
     * @return 市场名称和商品选品指标
     */
    @Transactional(readOnly = true)
    public SupplierMarketOverviewRes overview(Long supplierId, LocalDate today) {
        List<String> marketNames = repository.marketNames(supplierId);
        SupplierMarketMetrics metric = repository.metrics(supplierId, today);
        BigDecimal rate = metric.selectionCount() == 0 ? BigDecimal.ZERO
                : BigDecimal.valueOf(metric.convertedSelectionCount()).movePointRight(2)
                .divide(BigDecimal.valueOf(metric.selectionCount()), 2, RoundingMode.HALF_UP);
        return new SupplierMarketOverviewRes(marketNames, metric.goodsCount(), metric.todaySelectionCount(),
                rate, metric.sellingChannelCount());
    }

    /**
     * 记录渠道选品的最早上架时间
     *
     * @param storeGoodsId 渠道选品记录 ID
     * @param listedAt 实际上架时间
     */
    public void recordListing(Long storeGoodsId, LocalDateTime listedAt) {
        repository.recordListing(storeGoodsId, listedAt);
    }
}
