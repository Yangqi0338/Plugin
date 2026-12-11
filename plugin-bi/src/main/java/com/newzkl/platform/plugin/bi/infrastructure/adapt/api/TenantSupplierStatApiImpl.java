package com.newzkl.platform.plugin.bi.infrastructure.adapt.api;

import cn.hutool.core.collection.CollUtil;
import com.newzkl.platform.base.biz.tenant.domain.adapt.api.TenantSupplierStatApi;
import com.newzkl.platform.base.biz.tenant.model.dto.TenantSupplierStatDTO;
import com.newzkl.platform.base.common.core.model.money.Money;
import com.newzkl.platform.base.common.ddd.infrastructure.mybatis.model.BizCountMap;
import com.newzkl.platform.base.common.ddd.model.query.QuerySupport;
import com.newzkl.platform.plugin.bi.domain.adapt.repository.StatUnionRepository;
import com.newzkl.platform.plugin.bi.infrastructure.entity.channel.TenantSupplierDO;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * 租户供应商统计出站端口实现
 *
 * @author KC
 */
@Component
@RequiredArgsConstructor
public class TenantSupplierStatApiImpl implements TenantSupplierStatApi {

    private static final String USER_ID = "user_id";
    private static final String SUPPLIER_ID = "supplier_id";
    private static final String GOODS_COUNT = "goods_count";
    private static final String TRADE_AMOUNT = "trade_amount";

    private final StatUnionRepository statUnionRepository;

    @Override
    public TenantSupplierStatDTO summary(Long channelId) {
        if (channelId == null) {
            return empty(null, null);
        }
        QuerySupport query = new QuerySupport();
        query.addSumField(GOODS_COUNT, TRADE_AMOUNT);
        BizCountMap countMap = statUnionRepository.sumUnion(TenantSupplierDO.class,
                Map.of(USER_ID, channelId), null, null, query);
        if (countMap == null || countMap.isEmpty()) {
            return empty(channelId, null);
        }
        return toStat(channelId, null, countMap.get(0));
    }

    @Override
    public Map<Long, TenantSupplierStatDTO> summaryByChannelIds(List<Long> channelIds) {
        if (CollUtil.isEmpty(channelIds)) {
            return Map.of();
        }
        Map<Long, TenantSupplierStatDTO> result = new HashMap<>();
        for (Long channelId : channelIds) {
            if (channelId != null) {
                result.put(channelId, summary(channelId));
            }
        }
        return result;
    }

    @Override
    public Map<Long, TenantSupplierStatDTO> summaryBySupplierIds(Long channelId, List<Long> supplierIds) {
        if (channelId == null || CollUtil.isEmpty(supplierIds)) {
            return Map.of();
        }
        QuerySupport query = new QuerySupport();
        query.addSumField(GOODS_COUNT, TRADE_AMOUNT);
        query.addGroupField(SUPPLIER_ID);
        BizCountMap countMap = statUnionRepository.sumUnion(TenantSupplierDO.class,
                Map.of(USER_ID, channelId), null, null, query);
        if (countMap == null || countMap.isEmpty()) {
            return Map.of();
        }
        Map<Long, TenantSupplierStatDTO> result = new HashMap<>();
        for (Map<String, Object> row : countMap) {
            Long supplierId = number(row.get("count0"));
            if (supplierId == null || !supplierIds.contains(supplierId)) {
                continue;
            }
            result.put(supplierId, toStat(channelId, supplierId, row));
        }
        return result;
    }

    private TenantSupplierStatDTO toStat(Long channelId, Long supplierId, Map<String, Object> row) {
        TenantSupplierStatDTO dto = new TenantSupplierStatDTO();
        dto.setChannelId(channelId);
        dto.setSupplierId(supplierId);
        Long goodsCount = number(row.get(GOODS_COUNT));
        dto.setGoodsCount(goodsCount == null ? 0L : goodsCount);
        dto.setTradeAmount(money(row.get(TRADE_AMOUNT)));
        return dto;
    }

    private TenantSupplierStatDTO empty(Long channelId, Long supplierId) {
        TenantSupplierStatDTO dto = new TenantSupplierStatDTO();
        dto.setChannelId(channelId);
        dto.setSupplierId(supplierId);
        dto.setGoodsCount(0L);
        dto.setTradeAmount(Money.ZERO);
        return dto;
    }

    private static Long number(Object value) {
        return value instanceof Number number ? number.longValue() : null;
    }

    private static Money money(Object value) {
        if (value instanceof Money money) {
            return money;
        }
        if (value instanceof Number number) {
            return Money.of(number.longValue());
        }
        return Money.ZERO;
    }
}
