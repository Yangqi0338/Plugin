package com.newzkl.platform.plugin.bi.domain.service.impl;

import com.newzkl.platform.base.common.ddd.infrastructure.mybatis.model.BizCountMap;
import com.newzkl.platform.plugin.bi.domain.service.BiStatSumDomain;
import com.newzkl.platform.plugin.bi.infrastructure.entity.admin.StoreGoodsSalesDO;
import com.newzkl.platform.plugin.bi.model.enums.BiStatRange;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.math.BigDecimal;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyMap;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

/**
 * {@code GoodsSalesStatDomainImpl#storeSalesCount} 门店总销量汇总测试
 *
 * <p>纯 JUnit 5 + Mockito, 不启动 Spring 容器。锁定: 按 {@code store_id} + 全部历史(TOTAL)
 * 求和 {@code sales_count}; 缺门店主键时不查库直接返回 0(不退化成全表口径);
 * 聚合结果按原始数值转 {@code long}, 不被 {@code Integer} 截断。</p>
 *
 * @author KC
 */
@ExtendWith(MockitoExtension.class)
@DisplayName("门店总销量汇总")
class GoodsSalesStatDomainImplStoreSalesCountTest {

    private static final Long STORE_ID = 7L;

    @Mock
    private BiStatSumDomain statSumDomain;

    private GoodsSalesStatDomainImpl goodsSalesStatDomain;

    @BeforeEach
    void setUp() {
        goodsSalesStatDomain = new GoodsSalesStatDomainImpl(statSumDomain);
    }

    /**
     * 单门店聚合结果按 sales_count 直接返回
     */
    @Test
    @DisplayName("按 store_id + TOTAL 汇总 sales_count")
    void shouldSumSalesCountByStoreId() {
        BizCountMap countMap = new BizCountMap();
        countMap.add(Map.of("sales_count", 42));
        when(statSumDomain.sum(eq(StoreGoodsSalesDO.class), eq(Map.<String, Object>of("store_id", STORE_ID)),
                eq(BiStatRange.TOTAL), any())).thenReturn(countMap);

        assertEquals(42L, goodsSalesStatDomain.storeSalesCount(STORE_ID));

        verify(statSumDomain).sum(eq(StoreGoodsSalesDO.class), eq(Map.<String, Object>of("store_id", STORE_ID)),
                eq(BiStatRange.TOTAL), any());
    }

    /**
     * 门店尚无销量: 聚合无数据返回 0
     */
    @Test
    @DisplayName("门店尚无销量返回 0")
    void shouldReturnZeroWhenNoSalesRow() {
        when(statSumDomain.sum(eq(StoreGoodsSalesDO.class), eq(Map.<String, Object>of("store_id", STORE_ID)),
                eq(BiStatRange.TOTAL), any())).thenReturn(new BizCountMap());

        assertEquals(0L, goodsSalesStatDomain.storeSalesCount(STORE_ID));
    }

    /**
     * 缺门店主键: 直接返回 0, 不查库(避免退化成全表口径)
     */
    @Test
    @DisplayName("缺 store_id 返回 0 且不查库")
    void shouldReturnZeroAndSkipQueryWhenStoreIdMissing() {
        assertEquals(0L, goodsSalesStatDomain.storeSalesCount(null));

        verify(statSumDomain, never()).sum(any(), anyMap(), any(), any());
    }

    /**
     * 实时表与日表合并后 SUM 结果是 BigDecimal: 按原始数值转 long, 不走 Integer 截断
     */
    @Test
    @DisplayName("聚合结果为 BigDecimal 时按 long 读取不溢出")
    void shouldReadDecimalSalesCountAsLong() {
        BizCountMap countMap = new BizCountMap();
        countMap.add(Map.of("sales_count", new BigDecimal("3000000000")));
        when(statSumDomain.sum(eq(StoreGoodsSalesDO.class), eq(Map.<String, Object>of("store_id", STORE_ID)),
                eq(BiStatRange.TOTAL), any())).thenReturn(countMap);

        assertEquals(3_000_000_000L, goodsSalesStatDomain.storeSalesCount(STORE_ID));
    }
}
