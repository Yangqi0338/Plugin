package com.newzkl.platform.plugin.bi.domain.service.impl;

import cn.hutool.core.collection.CollUtil;
import com.newzkl.platform.base.common.core.model.money.Money;
import com.newzkl.platform.base.common.ddd.facade.GoodsSalesSummary;
import com.newzkl.platform.base.common.ddd.infrastructure.mybatis.model.BizCountMap;
import com.newzkl.platform.base.common.ddd.model.query.QuerySupport;
import com.newzkl.platform.plugin.bi.domain.service.BiStatSumDomain;
import com.newzkl.platform.plugin.bi.domain.service.GoodsSalesStatDomain;
import com.newzkl.platform.plugin.bi.infrastructure.entity.admin.GoodsSalesDO;
import com.newzkl.platform.plugin.bi.infrastructure.entity.admin.MarketGoodsSalesDO;
import com.newzkl.platform.plugin.bi.infrastructure.entity.admin.StoreGoodsSalesDO;
import com.newzkl.platform.plugin.bi.model.enums.BiStatRange;
import com.newzkl.platform.plugin.bi.model.query.GoodsSalesQuery;
import com.newzkl.platform.plugin.bi.model.res.goods.GoodsSalesItemRes;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.Collection;
import java.util.Comparator;
import java.util.HashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;

/**
 * 商品销售(通用宽表)统计领域服务实现
 *
 * <p>宽表行是增量 delta, 按商品(SPU)或 SKU 分组汇总还原累计值。范围取
 * {@link BiStatRange#TOTAL}: 实时宽表只留当天、历史行在日宽表, 两份 Java 侧合并后顺序不可靠,
 * 故最终顺序与条数上限在合并后重排截断</p>
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class GoodsSalesStatDomainImpl implements GoodsSalesStatDomain {

    /** 返回条数上限(防大量数据返回) */
    private static final int MAX_LIMIT = 200;

    /** 汇总取数的维度主键分批大小(避免 IN 列表过长) */
    private static final int SPU_ID_BATCH_SIZE = 200;

    private final BiStatSumDomain statSumDomain;

    @Override
    public List<GoodsSalesItemRes> goodsSales(GoodsSalesQuery query) {
        String groupColumn = Boolean.TRUE.equals(query.getGroupBySku()) ? "sku_id" : "spu_id";
        QuerySupport.SortItem sortItem = sortItem(query);
        String sortColumn = sortItem.field();
        boolean desc = !"ASC".equalsIgnoreCase(sortItem.mode());
        int limit = limit(query.getLimit());
        query.addField(groupColumn);
        query.addSumField("sales_count", "supply_amount", "pay_amount");
        query.addGroupField(groupColumn);
        query.setLimit(limit);

        BizCountMap countMap = statSumDomain.sum(GoodsSalesDO.class, query.getDimFilters(),
                BiStatRange.TOTAL, query);
        if (CollUtil.isEmpty(countMap)) {
            return new ArrayList<>();
        }
        List<GoodsSalesDO> rows = new ArrayList<>(countMap.toList(GoodsSalesDO.class));
        // 实时表与日表合并后顺序不可靠: 按排序指标重排后再截断
        Comparator<GoodsSalesDO> comparator =
                Comparator.comparing((GoodsSalesDO row) -> metric(row, sortColumn));
        rows.sort(desc ? comparator.reversed() : comparator);
        List<GoodsSalesItemRes> list = new ArrayList<>(Math.min(rows.size(), limit));
        for (GoodsSalesDO row : rows.subList(0, Math.min(rows.size(), limit))) {
            if (row.getSpuId() == null && row.getSkuId() == null) {
                continue;
            }
            list.add(toItem(row));
        }
        return list;
    }

    @Override
    public Map<Long, GoodsSalesSummary> marketGoodsSales(Collection<Long> marketIds) {
        Map<Long, GoodsSalesSummary> summaryMap = new HashMap<>();
        if (CollUtil.isEmpty(marketIds)) {
            log.warn("[BI][goods-sales] 市场销售汇总缺少市场集合, 返回空结果(不退化为全表口径)");
            return summaryMap;
        }
        List<Long> distinctMarketIds = new ArrayList<>(new LinkedHashSet<>(marketIds));
        // 分批 IN: 市场集合可能很大, 单条 SQL 的 IN 列表不宜过长
        for (int from = 0; from < distinctMarketIds.size(); from += SPU_ID_BATCH_SIZE) {
            List<Long> batch = distinctMarketIds.subList(from,
                    Math.min(from + SPU_ID_BATCH_SIZE, distinctMarketIds.size()));
            GoodsSalesQuery query = new GoodsSalesQuery();
            query.addField("market_id");
            query.addSumField("sales_count", "sales_amount");
            query.addGroupField("market_id");
            BizCountMap countMap = statSumDomain.sum(MarketGoodsSalesDO.class,
                    Map.<String, Object>of("market_id", batch), BiStatRange.TOTAL, query);
            if (CollUtil.isEmpty(countMap)) {
                continue;
            }
            for (MarketGoodsSalesDO row : countMap.toList(MarketGoodsSalesDO.class)) {
                if (row.getMarketId() == null) {
                    continue;
                }
                GoodsSalesSummary summary = new GoodsSalesSummary();
                summary.setSalesCount(row.getSalesCount() == null ? 0 : row.getSalesCount());
                summary.setSalesAmount(row.getSalesAmount() == null ? Money.ZERO : row.getSalesAmount());
                summaryMap.put(row.getMarketId(), summary);
            }
        }
        return summaryMap;
    }

    @Override
    public long storeSalesCount(Long storeId) {
        if (storeId == null) {
            log.warn("[BI][store-sales] 门店总销量缺少门店主键, 返回 0(不退化为全表口径)");
            return 0L;
        }
        QuerySupport query = new QuerySupport();
        query.addSumField("sales_count");
        BizCountMap countMap = statSumDomain.sum(StoreGoodsSalesDO.class,
                Map.<String, Object>of("store_id", storeId), BiStatRange.TOTAL, query);
        if (CollUtil.isEmpty(countMap)) {
            return 0L;
        }
        long total = 0L;
        for (Map<String, Object> row : countMap) {
            // 实时表与日表合并后 SUM 结果被转成 BigDecimal: 按原始数值取 long, 不经过 Integer 截断
            Object value = row.get("sales_count");
            if (value instanceof Number number) {
                total += new BigDecimal(number.toString()).longValue();
            }
        }
        return total;
    }

    private GoodsSalesItemRes toItem(GoodsSalesDO row) {
        GoodsSalesItemRes item = new GoodsSalesItemRes();
        item.setSpuId(row.getSpuId());
        item.setSkuId(row.getSkuId());
        item.setSalesCount(row.getSalesCount());
        item.setSupplyAmount(row.getSupplyAmount() == null ? Money.ZERO : row.getSupplyAmount());
        item.setPayAmount(row.getPayAmount() == null ? Money.ZERO : row.getPayAmount());
        return item;
    }

    /**
     * 解析排序项: 分组聚合查询不套枚举默认项, 无显式排序时补默认指标
     *
     * @param query 查询条件
     * @return 排序项, 恒非 null
     */
    private QuerySupport.SortItem sortItem(GoodsSalesQuery query) {
        QuerySupport.SortItem sortItem = CollUtil.getFirst(query.getSortItems());
        if (sortItem != null) {
            return sortItem;
        }
        // 分组聚合查询不套枚举默认项, 未知编码也会被跳过: 显式落默认指标, 保证 SQL 侧取批有序
        if (CollUtil.isNotEmpty(query.getSortField())) {
            query.getSortField().clear();
        }
        if (CollUtil.isNotEmpty(query.getSortMode())) {
            query.getSortMode().clear();
        }
        query.initSortField(GoodsSalesQuery.SortField.DEFAULT.getField(), true);
        return CollUtil.getFirst(query.getSortItems());
    }

    /**
     * 取排序指标的数值(统一转 BigDecimal 以便比较, 缺值按 0)
     */
    private BigDecimal metric(GoodsSalesDO row, String sortColumn) {
        if (GoodsSalesQuery.SortField.SALES_COUNT.getField().equals(sortColumn)) {
            return row.getSalesCount() == null ? BigDecimal.ZERO : BigDecimal.valueOf(row.getSalesCount());
        }
        if (GoodsSalesQuery.SortField.PAY_AMOUNT.getField().equals(sortColumn)) {
            return row.getPayAmount() == null ? BigDecimal.ZERO : row.getPayAmount().getAmount();
        }
        return row.getSupplyAmount() == null ? BigDecimal.ZERO : row.getSupplyAmount().getAmount();
    }

    /**
     * 条数上限钳制: 空按上限, 越界按边界值
     */
    private int limit(Integer limit) {
        if (limit == null || limit < 1) {
            return MAX_LIMIT;
        }
        return Math.min(limit, MAX_LIMIT);
    }
}