package com.newzkl.platform.plugin.bi.application.spi;

import cn.hutool.core.collection.CollUtil;
import com.newzkl.platform.base.common.ddd.facade.GoodsSalesSummary;
import com.newzkl.platform.base.common.ddd.spi.GoodsSalesProvider;
import com.newzkl.platform.plugin.bi.domain.service.GoodsSalesStatDomain;
import com.newzkl.platform.plugin.bi.model.query.GoodsSalesQuery;
import com.newzkl.platform.plugin.bi.model.res.goods.GoodsSalesItemRes;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import java.util.ArrayList;
import java.util.Collection;
import java.util.HashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;

/**
 * 商品销量提供方实现
 *
 * <p>按一批商品取统一商品销售宽表的累计销量: 商品集合按批取数(同一条 SQL 用集合过滤), 无成交的商品不落键由调用方按 0 处理。
 * 不传售卖主体即平台口径, 传渠道商则按该渠道商归属过滤</p>
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class GoodsSalesProviderImpl implements GoodsSalesProvider {

    /** 单批商品主键数上限(与宽表查询的条数上限对齐) */
    private static final int SPU_ID_BATCH_SIZE = 200;

    private final GoodsSalesStatDomain goodsSalesStatDomain;

    @Override
    public Map<Long, Integer> queryGoodsSales(Collection<Long> spuIds) {
        return querySales(null, spuIds);
    }

    @Override
    public Map<Long, Integer> queryChannelGoodsSales(Long channelId, Collection<Long> spuIds) {
        if (channelId == null) {
            log.warn("[BI][goods-sales] 渠道商商品销量取数缺少渠道商账号, 返回空结果");
            return new HashMap<>();
        }
        return querySales(channelId, spuIds);
    }

    @Override
    public Map<Long, GoodsSalesSummary> queryMarketGoodsSales(Collection<Long> marketIds) {
        if (CollUtil.isEmpty(marketIds)) {
            return new HashMap<>();
        }
        Map<Long, GoodsSalesSummary> summaryMap = goodsSalesStatDomain.marketGoodsSales(marketIds);
        return summaryMap == null ? new HashMap<>() : summaryMap;
    }

    /**
     * 按商品批量取累计销量(两种口径共用同一条主流程)
     *
     * @param channelId 渠道商账号; 为 null 表示平台口径(不加售卖主体过滤)
     * @param spuIds    商品(SPU)主键集合
     * @return 商品主键 → 累计销量; 无成交的商品不落键
     */
    private Map<Long, Integer> querySales(Long channelId, Collection<Long> spuIds) {
        Map<Long, Integer> sellNumMap = new HashMap<>();
        if (CollUtil.isEmpty(spuIds)) {
            return sellNumMap;
        }
        List<Long> distinctSpuIds = new ArrayList<>(new LinkedHashSet<>(spuIds));
        for (int from = 0; from < distinctSpuIds.size(); from += SPU_ID_BATCH_SIZE) {
            List<Long> batch = distinctSpuIds.subList(from,
                    Math.min(from + SPU_ID_BATCH_SIZE, distinctSpuIds.size()));
            GoodsSalesQuery query = new GoodsSalesQuery();
            Map<String, Object> dimFilters = new HashMap<>(2);
            if (channelId != null) {
                dimFilters.put("channel_id", channelId);
            }
            // 商品维度用集合过滤(一次取一批), 按商品分组汇总销量
            dimFilters.put("spu_id", batch);
            query.setDimFilters(dimFilters);
            query.setLimit(batch.size());
            for (GoodsSalesItemRes item : goodsSalesStatDomain.goodsSales(query)) {
                if (item.getSpuId() == null) {
                    continue;
                }
                sellNumMap.put(item.getSpuId(), item.getSalesCount() == null ? 0 : item.getSalesCount());
            }
        }
        log.info("[BI][goods-sales] 商品销量取数完成: channelId={}, spuCount={}, hitCount={}",
                channelId, distinctSpuIds.size(), sellNumMap.size());
        return sellNumMap;
    }
}