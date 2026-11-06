package com.newzkl.platform.plugin.bi.model.query;

import com.newzkl.platform.base.common.ddd.model.query.QuerySupport;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * 商品销售查询排序测试
 *
 * <p>锁三个指标编码与默认货款倒序; 分组聚合查询不套枚举默认项, 由统计域补默认</p>
 *
 * @author KC
 */
@DisplayName("商品销售查询排序")
class GoodsSalesQuerySortTest {

    @Test
    @DisplayName("未传排序: 默认货款金额倒序")
    void defaultSort_shouldBeSupplyAmountDesc() {
        List<QuerySupport.SortItem> items = new GoodsSalesQuery().getSortItems();

        assertEquals(1, items.size());
        assertEquals("supply_amount", items.get(0).field());
        assertEquals("DESC", items.get(0).mode());
    }

    @Test
    @DisplayName("编码 1 销量 / 2 付款金额")
    void codes_shouldResolveToMetricAliases() {
        GoodsSalesQuery query = new GoodsSalesQuery();
        query.setSortField(List.of("1", "2"));

        List<QuerySupport.SortItem> items = query.getSortItems();

        assertEquals(List.of("sales_count", "pay_amount"),
                items.stream().map(QuerySupport.SortItem::field).toList());
        assertEquals(List.of("DESC", "DESC"), items.stream().map(QuerySupport.SortItem::mode).toList());
    }

    @Test
    @DisplayName("分组查询显式编码仍生效, 但不再套默认项")
    void groupedQuery_shouldResolveExplicitCodeButSkipDefault() {
        GoodsSalesQuery explicit = new GoodsSalesQuery();
        explicit.addGroupField("spu_id");
        explicit.setSortField(List.of("2"));
        assertEquals("pay_amount", explicit.getSortItems().get(0).field());

        GoodsSalesQuery noSort = new GoodsSalesQuery();
        noSort.addGroupField("spu_id");
        assertTrue(noSort.getSortItems().isEmpty());
    }

    @Test
    @DisplayName("分组后补默认指标: SQL 侧仍有 ORDER BY, LIMIT 取批有序")
    void groupedQuery_afterDefault_shouldEmitSortSql() {
        GoodsSalesQuery query = new GoodsSalesQuery();
        query.addGroupField("spu_id");
        query.initSortField(GoodsSalesQuery.SortField.DEFAULT.getField(), true);

        assertEquals("order by supply_amount DESC", query.getSortSQL());
    }
}
