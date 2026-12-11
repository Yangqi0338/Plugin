package com.newzkl.platform.plugin.bi.infrastructure.adapt.api;

import com.newzkl.platform.base.biz.tenant.model.dto.TenantSupplierStatDTO;
import com.newzkl.platform.base.common.core.model.money.Money;
import com.newzkl.platform.base.common.ddd.infrastructure.mybatis.model.BizCountMap;
import com.newzkl.platform.base.common.ddd.model.query.QuerySupport;
import com.newzkl.platform.plugin.bi.domain.adapt.repository.StatUnionRepository;
import com.newzkl.platform.plugin.bi.infrastructure.entity.BIBaseDO;
import com.newzkl.platform.plugin.bi.infrastructure.entity.channel.TenantSupplierDO;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.time.LocalDate;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;

/**
 * 租户供应商统计出站端口实现测试
 *
 * @author KC
 */
class TenantSupplierStatApiImplTest {

    @Test
    @DisplayName("渠道汇总读取商品件数和成交额")
    void shouldReadChannelSummary() {
        BizCountMap countMap = new BizCountMap();
        Map<String, Object> row = new HashMap<>();
        row.put("goods_count", 7L);
        row.put("trade_amount", Money.of(12300L));
        countMap.add(row);

        TenantSupplierStatApiImpl api = new TenantSupplierStatApiImpl(new FakeStatUnionRepository(countMap));

        TenantSupplierStatDTO result = api.summary(100L);

        assertEquals(100L, result.getChannelId());
        assertEquals(7L, result.getGoodsCount());
        assertEquals(12300L, result.getTradeAmount().getCent());
    }

    @Test
    @DisplayName("供应商分组读取 count0 作为供应商ID")
    void shouldReadSupplierRows() {
        BizCountMap countMap = new BizCountMap();
        Map<String, Object> row = new HashMap<>();
        row.put("count0", 20L);
        row.put("goods_count", 3L);
        row.put("trade_amount", Money.of(500L));
        countMap.add(row);

        TenantSupplierStatApiImpl api = new TenantSupplierStatApiImpl(new FakeStatUnionRepository(countMap));

        Map<Long, TenantSupplierStatDTO> result = api.summaryBySupplierIds(100L, List.of(20L));

        assertEquals(1, result.size());
        assertEquals(20L, result.get(20L).getSupplierId());
        assertEquals(3L, result.get(20L).getGoodsCount());
        assertEquals(500L, result.get(20L).getTradeAmount().getCent());
    }

    /**
     * 固定返回预置聚合结果的仓储替身
     */
    private static final class FakeStatUnionRepository implements StatUnionRepository {

        private final BizCountMap countMap;

        private FakeStatUnionRepository(BizCountMap countMap) {
            this.countMap = countMap;
        }

        @Override
        public <T extends BIBaseDO> BizCountMap sumUnion(Class<T> entityClass, Long userId, LocalDate from,
                                                         LocalDate to, QuerySupport query) {
            return countMap;
        }

        @Override
        public <T extends BIBaseDO> BizCountMap sumUnion(Class<T> entityClass, Map<String, Object> dimFilters,
                                                         LocalDate from, LocalDate to, QuerySupport query) {
            return countMap;
        }
    }
}
