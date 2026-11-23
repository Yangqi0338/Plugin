package com.newzkl.platform.plugin.bi.infrastructure.dao;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.newzkl.platform.plugin.bi.infrastructure.entity.MarketStoreGoodsListingDO;
import com.newzkl.platform.plugin.bi.model.dto.SupplierMarketMetrics;
import org.apache.ibatis.annotations.Insert;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;

import java.time.LocalDateTime;
import java.util.List;

/**
 * 供应商市场统计查询与首上架记录
 */
@Mapper
public interface SupplierMarketOverviewDAO extends BaseMapper<MarketStoreGoodsListingDO> {

    String BOUND_MARKETS = """
            SELECT DISTINCT market.id, market.market_name
            FROM market_relation binding
            JOIN market ON market.id = binding.market_id AND market.del_flag = 0
            WHERE binding.relation_type = #{supplierType} AND binding.target_id = #{supplierId}
            """;

    /**
     * 查询供应商绑定的市场名称
     *
     * @param supplierId 供应商账号 ID
     * @param supplierType 市场供应商关系类型
     * @return 市场名称列表
     */
    @Select("SELECT market_name FROM (" + BOUND_MARKETS + ") scoped ORDER BY id")
    List<String> marketNames(@Param("supplierId") Long supplierId, @Param("supplierType") int supplierType);

    /**
     * 查询供应商市场商品指标
     *
     * @param supplierId 供应商账号 ID
     * @param supplierType 市场供应商关系类型
     * @param goodsType 市场商品关系类型
     * @param spuType 商品级选品类型
     * @param listedState 商品上架状态
     * @param start 今日统计开始时间，含边界
     * @param end 今日统计结束时间，不含边界
     * @return 商品和渠道选品统计
     */
    @Select("""
            WITH bound_markets AS (
            """ + BOUND_MARKETS + """
            ), catalog AS (
                SELECT DISTINCT relation.market_id, relation.target_id AS spu_id
                FROM bound_markets market
                JOIN market_relation relation ON relation.market_id = market.id
                    AND relation.relation_type = #{goodsType}
                JOIN spu ON spu.id = relation.target_id AND spu.del_flag = 0
            ), selections AS (
                SELECT picked.channel_id, picked.state, picked.create_time,
                       CASE WHEN fact.store_goods_id IS NOT NULL THEN fact.first_listed_at
                            WHEN picked.state = #{listedState} THEN picked.up_time END AS first_listed_at
                FROM catalog
                JOIN store_goods picked ON picked.market_id = catalog.market_id AND picked.spu_id = catalog.spu_id
                    AND picked.del_flag = 0 AND picked.data_type = #{spuType} AND picked.channel_id IS NOT NULL
                LEFT JOIN bi_market_store_goods_listing fact ON fact.store_goods_id = picked.id
            )
            SELECT (SELECT COUNT(DISTINCT spu_id) FROM catalog) AS goodsCount,
                   COUNT(CASE WHEN create_time >= #{start} AND create_time < #{end} THEN 1 END) AS todaySelectionCount,
                   COUNT(*) AS selectionCount,
                   COUNT(CASE WHEN first_listed_at >= create_time
                               AND first_listed_at <= TIMESTAMPADD(DAY, 7, create_time) THEN 1 END)
                       AS convertedSelectionCount,
                   COUNT(DISTINCT CASE WHEN state = #{listedState} THEN channel_id END) AS sellingChannelCount
            FROM selections
            """)
    SupplierMarketMetrics metrics(@Param("supplierId") Long supplierId, @Param("supplierType") int supplierType,
                                  @Param("goodsType") int goodsType, @Param("spuType") long spuType,
                                  @Param("listedState") int listedState, @Param("start") LocalDateTime start,
                                  @Param("end") LocalDateTime end);

    /**
     * 记录渠道选品的最早上架时间
     *
     * @param storeGoodsId 渠道选品记录 ID
     * @param listedAt 实际上架时间
     * @return 受影响的记录数
     */
    @Insert("""
            INSERT INTO bi_market_store_goods_listing (store_goods_id, first_listed_at)
            VALUES (#{storeGoodsId}, #{listedAt})
            ON DUPLICATE KEY UPDATE first_listed_at = LEAST(first_listed_at, #{listedAt})
            """)
    int recordListing(@Param("storeGoodsId") Long storeGoodsId, @Param("listedAt") LocalDateTime listedAt);
}
