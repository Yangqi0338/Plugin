package com.newzkl.platform.plugin.bi.application.service;

import com.newzkl.platform.base.biz.goods.facade.model.GoodsTagMaintainItem;
import com.newzkl.platform.base.biz.goods.facade.model.SpuTagCodeVO;
import com.newzkl.platform.base.biz.goods.model.tag.SpuTagDefinition;
import com.newzkl.platform.plugin.bi.domain.adapt.api.GoodsTagStatApi;
import com.newzkl.platform.plugin.bi.domain.adapt.api.SpuTagCategoryApi;
import com.newzkl.platform.plugin.bi.domain.adapt.repository.SpuTagOrderFactRepository;
import com.newzkl.platform.plugin.bi.domain.config.StatTagProperties;
import com.newzkl.platform.plugin.bi.domain.tag.SpuTagMetric;
import com.newzkl.platform.plugin.bi.domain.tag.SpuTagStatDomain;
import com.newzkl.platform.plugin.bi.model.dto.tag.SpuTagMetricRow;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.ArrayList;

import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.stream.Collectors;

/**
 * 统计标签每日计算
 *
 * <p>先完成全部数据读取与判定, 再统一回写; 读取或计算失败直接抛出, 由任务层记录并放弃本轮写入。</p>
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class SpuTagCalculateService {

    private final SpuTagOrderFactRepository factRepository;
    private final SpuTagCategoryApi categoryApi;
    private final SpuTagStatDomain statDomain;
    private final GoodsTagStatApi goodsTagStatApi;

    /**
     * 执行一次全量计算与回写
     */
    public void calculate() {
        LocalDate end = LocalDate.now().minusDays(1);
        LocalDate start = end.minusDays(StatTagProperties.windowDays - 1L);
        Map<Long, SpuTagMetric> metrics = loadMetrics(start, end);
        Map<Long, Long> categoryBySpu = categoryApi.categoryBySpuIds(metrics.keySet());
        Set<Long> hotSale = statDomain.hotSale(metrics.values(), categoryBySpu,
                StatTagProperties.hotSaleMinOrders, StatTagProperties.hotSaleTopPercent);
        Set<Long> lowAfterSales = statDomain.lowAfterSales(metrics.values(), categoryBySpu,
                StatTagProperties.lowAfterSalesMinOrders, StatTagProperties.lowAfterSalesMaxRate);
        List<SpuTagCodeVO> existing = goodsTagStatApi.persisted(List.of(
                SpuTagDefinition.HOT_SALE.getCode(), SpuTagDefinition.LOW_AFTER_SALES.getCode()));
        write(SpuTagDefinition.HOT_SALE, hotSale, existing);
        write(SpuTagDefinition.LOW_AFTER_SALES, lowAfterSales, existing);
        log.info("[BI][stat-tag] 计算完成 window={}~{} 有单SPU={} 热卖={} 低售后率={}",
                start, end, metrics.size(), hotSale.size(), lowAfterSales.size());
    }

    private Map<Long, SpuTagMetric> loadMetrics(LocalDate start, LocalDate end) {
        Map<Long, SpuTagMetric> metrics = new LinkedHashMap<>();
        for (SpuTagMetricRow row : factRepository.aggregate(start, end)) {
            if (row.getSpuId() == null) {
                continue;
            }
            metrics.put(row.getSpuId(), new SpuTagMetric(row.getSpuId(),
                    row.getPayOrderCount() == null ? 0L : row.getPayOrderCount(),
                    row.getAfterSaleOrderCount() == null ? 0L : row.getAfterSaleOrderCount()));
        }
        return metrics;
    }

    private void write(SpuTagDefinition tag, Set<Long> hits, List<SpuTagCodeVO> existing) {
        String tagCode = tag.getCode();
        Set<Long> tagged = existing.stream()
                .filter(persisted -> tagCode.equals(persisted.getCode()))
                .map(SpuTagCodeVO::getSpuId)
                .collect(Collectors.toSet());
        Set<Long> candidates = new HashSet<>(hits);
        candidates.addAll(tagged);
        if (candidates.isEmpty()) {
            return;
        }
        LocalDateTime now = LocalDateTime.now();
        LocalDateTime expire = now.plusHours(StatTagProperties.tagExpireHours);
        List<GoodsTagMaintainItem> items = new ArrayList<>(candidates.size());
        for (Long spuId : candidates) {
            GoodsTagMaintainItem item = new GoodsTagMaintainItem();
            item.setSpuId(spuId);
            item.setTagCode(tagCode);
            item.setHit(hits.contains(spuId));
            item.setEffectiveTime(now);
            item.setExpireTime(expire);
            items.add(item);
        }
        goodsTagStatApi.maintain(items);
    }
}
