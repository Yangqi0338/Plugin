package com.newzkl.platform.plugin.bi.domain.repository;

import com.newzkl.platform.plugin.bi.model.dto.SupplierMarketMetrics;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;

/**
 * 供应商市场统计查询及首上架事实仓储
 */
public interface SupplierMarketOverviewRepository {

    /**
     * 查询供应商绑定的市场名称
     *
     * @param supplierId 供应商账号 ID
     * @return 市场名称列表
     */
    List<String> marketNames(Long supplierId);

    /**
     * 查询供应商市场商品指标
     *
     * @param supplierId 供应商账号 ID
     * @param today 统计所属业务日期
     * @return 商品和渠道选品统计
     */
    SupplierMarketMetrics metrics(Long supplierId, LocalDate today);

    /**
     * 记录渠道选品的最早上架时间
     *
     * @param storeGoodsId 渠道选品记录 ID
     * @param listedAt 实际上架时间
     */
    void recordListing(Long storeGoodsId, LocalDateTime listedAt);
}
