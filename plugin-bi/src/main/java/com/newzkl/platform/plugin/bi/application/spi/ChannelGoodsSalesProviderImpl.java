package com.newzkl.platform.plugin.bi.application.spi;

import cn.hutool.core.collection.CollUtil;
import com.newzkl.platform.base.biz.market.domain.adapt.spi.ChannelGoodsSalesProvider;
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
 * 渠道商商品销量提供方实现
 *
 * <p>按渠道商 + 一批商品取统一商品销售宽表的累计销量: 商品集合按批取数(同一条 SQL 用集合过滤),
 * 无成交的商品不落键由调用方按 0 处理</p>
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class ChannelGoodsSalesProviderImpl implements ChannelGoodsSalesProvider {

    /** 单批商品主键数上限(与宽表查询的条数上限对齐) */
    private static final int SPU_ID_BATCH_SIZE = 200;

    private final GoodsSalesStatDomain goodsSalesStatDomain;

    @Override
    public Map<Long, Integer> queryChannelGoodsSales(Long channelId, Collection<Long> spuIds) {
        Map<Long, Integer> sellNumMap = new HashMap<>();
        if (channelId == null || CollUtil.isEmpty(spuIds)) {
            return sellNumMap;
        }
        List<Long> distinctSpuIds = new ArrayList<>(new LinkedHashSet<>(spuIds));
        for (int from = 0; from < distinctSpuIds.size(); from += SPU_ID_BATCH_SIZE) {
            List<Long> batch = distinctSpuIds.subList(from,
                    Math.min(from + SPU_ID_BATCH_SIZE, distinctSpuIds.size()));
            GoodsSalesQuery query = new GoodsSalesQuery();
            // 归属渠道商 + 本批商品, 按商品分组汇总销量
            Map<String, Object> dimFilters = new HashMap<>(2);
            dimFilters.put("channel_id", channelId);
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
        log.info("[BI][channel-goods-sales] 铺货商品销量取数完成: channelId={}, spuCount={}, hitCount={}",
                channelId, distinctSpuIds.size(), sellNumMap.size());
        return sellNumMap;
    }
}