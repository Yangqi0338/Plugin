package com.newzkl.platform.plugin.bi.domain.service.impl;

import cn.hutool.core.collection.CollUtil;
import cn.hutool.core.util.StrUtil;
import com.newzkl.platform.base.common.core.model.money.Money;
import com.newzkl.platform.base.common.ddd.infrastructure.mybatis.model.BizCountMap;
import com.newzkl.platform.plugin.bi.domain.service.BiStatSumDomain;
import com.newzkl.platform.plugin.bi.domain.service.GoodsSalesStatDomain;
import com.newzkl.platform.plugin.bi.infrastructure.entity.admin.GoodsSalesDO;
import com.newzkl.platform.plugin.bi.model.enums.BiStatRange;
import com.newzkl.platform.plugin.bi.model.query.GoodsSalesQuery;
import com.newzkl.platform.plugin.bi.model.res.goods.GoodsSalesItemRes;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;

/**
 * 商品销售(通用宽表)统计领域服务实现
 *
 * <p>宽表行是增量 delta, 按 {@code spu_id}(或 {@code sku_id})分组 SUM 还原累计值。范围取
 * {@link BiStatRange#TOTAL}: 实时宽表只留当天、历史行在日宽表, 两份 Java 侧合并后顺序不可靠,
 * 故最终顺序与条数上限在合并后重排截断</p>
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class GoodsSalesStatDomainImpl implements GoodsSalesStatDomain {

    /** 排序指标: 销量 */
    private static final String SORT_BY_COUNT = "count";

    /** 排序指标: C 端用户付款金额 */
    private static final String SORT_BY_PAY_AMOUNT = "payAmount";

    /** 返回条数上限(防大量数据返回) */
    private static final int MAX_LIMIT = 200;

    private final BiStatSumDomain statSumDomain;

    @Override
    public List<GoodsSalesItemRes> goodsSales(GoodsSalesQuery query) {
        String groupColumn = Boolean.TRUE.equals(query.getGroupBySku()) ? "sku_id" : "spu_id";
        String sortColumn = sortColumn(query.getSortBy());
        int limit = limit(query.getLimit());
        query.addField(groupColumn);
        query.addSumField("sales_count", "supply_amount", "pay_amount");
        query.addGroupField(groupColumn);
        query.initSortField(sortColumn, true);
        query.setLimit(limit);

        BizCountMap countMap = statSumDomain.sum(GoodsSalesDO.class, query.getDimFilters(),
                BiStatRange.TOTAL, query);
        if (CollUtil.isEmpty(countMap)) {
            return new ArrayList<>();
        }
        List<GoodsSalesDO> rows = new ArrayList<>(countMap.camelKeyCountMap().toList(GoodsSalesDO.class));
        // 实时表与日表合并后顺序不可靠: 按排序指标重排后再截断
        rows.sort(Comparator.comparing((GoodsSalesDO row) -> metric(row, sortColumn), Comparator.reverseOrder()));
        List<GoodsSalesItemRes> list = new ArrayList<>(Math.min(rows.size(), limit));
        for (GoodsSalesDO row : rows.subList(0, Math.min(rows.size(), limit))) {
            if (row.getSpuId() == null && row.getSkuId() == null) {
                continue;
            }
            list.add(toItem(row));
        }
        return list;
    }

    private GoodsSalesItemRes toItem(GoodsSalesDO row) {
        GoodsSalesItemRes item = new GoodsSalesItemRes();
        item.setSpuId(row.getSpuId());
        item.setSkuId(row.getSkuId());
        item.setSalesCount(row.getSalesCount());
        item.setSupplyAmount(Money.of(row.getSupplyAmount() == null ? BigDecimal.ZERO : row.getSupplyAmount()));
        item.setPayAmount(Money.of(row.getPayAmount() == null ? BigDecimal.ZERO : row.getPayAmount()));
        return item;
    }

    /**
     * 排序指标名 → 宽表列名
     *
     * @param sortBy 排序指标编码, 空或非法值按货款金额
     */
    private String sortColumn(String sortBy) {
        if (SORT_BY_COUNT.equalsIgnoreCase(StrUtil.trim(sortBy))) {
            return "sales_count";
        }
        if (SORT_BY_PAY_AMOUNT.equalsIgnoreCase(StrUtil.trim(sortBy))) {
            return "pay_amount";
        }
        return "supply_amount";
    }

    /**
     * 取排序指标的数值(统一转 BigDecimal 以便比较, 缺值按 0)
     */
    private BigDecimal metric(GoodsSalesDO row, String sortColumn) {
        if ("sales_count".equals(sortColumn)) {
            return row.getSalesCount() == null ? BigDecimal.ZERO : BigDecimal.valueOf(row.getSalesCount());
        }
        if ("pay_amount".equals(sortColumn)) {
            return row.getPayAmount() == null ? BigDecimal.ZERO : row.getPayAmount();
        }
        return row.getSupplyAmount() == null ? BigDecimal.ZERO : row.getSupplyAmount();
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