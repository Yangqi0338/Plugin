package com.newzkl.platform.plugin.platform.infrastructure.adapt.api;

import com.baomidou.mybatisplus.core.conditions.query.QueryWrapper;
import com.newzkl.platform.base.biz.order.infrastructure.dao.order.OrderDAO;
import com.newzkl.platform.base.biz.order.infrastructure.entity.OrderDO;
import com.newzkl.platform.base.biz.tenant.domain.adapt.api.TenantSupplierStatApi;
import com.newzkl.platform.base.biz.tenant.domain.context.TenantContext;
import com.newzkl.platform.base.biz.tenant.model.dto.TenantSupplierStatDTO;
import com.newzkl.platform.base.biz.tenant.model.req.TenantSupplierStatQuery;
import com.newzkl.platform.base.common.core.model.money.Money;
import com.newzkl.platform.base.common.ddd.model.enums.audit.AuditEnum;
import com.newzkl.platform.plugin.platform.infrastructure.dao.PlatformSpuDAO;
import com.newzkl.platform.plugin.platform.infrastructure.dao.PlatformSupplierDAO;
import com.newzkl.platform.plugin.platform.infrastructure.entity.PlatformSpuDO;
import com.newzkl.platform.plugin.platform.infrastructure.entity.PlatformSupplierDO;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

import java.util.HashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

/**
 * 自营平台租户供应商统计出站端口实现
 *
 * <p>供应商和 SPU 按 tenant_id 实时聚合，订单按 channel_id 实时聚合；
 * 不依赖 BI 宽表，也不依赖 order.tenant_id。</p>
 *
 * @author KC
 */
@Component
@RequiredArgsConstructor
public class TenantSupplierStatApiImpl implements TenantSupplierStatApi {

    private final PlatformSupplierDAO platformSupplierDAO;
    private final PlatformSpuDAO platformSpuDAO;
    private final OrderDAO orderDAO;

    @Override
    public Map<Long, TenantSupplierStatDTO> summaryByTenants(List<TenantSupplierStatQuery> queries) {
        if (queries == null || queries.isEmpty()) {
            return Map.of();
        }
        Map<Long, TenantSupplierStatDTO> result = new HashMap<>();
        Map<Long, Long> channelToTenant = new HashMap<>();
        Set<Long> tenantIds = new LinkedHashSet<>();
        Set<Long> channelIds = new LinkedHashSet<>();
        for (TenantSupplierStatQuery query : queries) {
            if (query == null || query.getTenantId() == null) {
                continue;
            }
            result.put(query.getTenantId(), empty(query.getTenantId()));
            tenantIds.add(query.getTenantId());
            if (query.getChannelId() != null) {
                channelIds.add(query.getChannelId());
                channelToTenant.put(query.getChannelId(), query.getTenantId());
            }
        }
        if (tenantIds.isEmpty()) {
            return Map.of();
        }
        List<Long> tenantIdList = List.copyOf(tenantIds);
        fillSupplierCount(result, tenantIdList);
        fillGoodsCount(result, tenantIdList);
        fillTradeAmount(result, List.copyOf(channelIds), channelToTenant);
        return result;
    }

    private void fillSupplierCount(Map<Long, TenantSupplierStatDTO> result, List<Long> tenantIds) {
        QueryWrapper<PlatformSupplierDO> wrapper = new QueryWrapper<PlatformSupplierDO>()
                .select("tenant_id", "COUNT(*) AS supplier_count")
                .in("tenant_id", tenantIds)
                .groupBy("tenant_id");
        List<Map<String, Object>> rows = TenantContext.callIgnore(() -> platformSupplierDAO.selectMaps(wrapper));
        for (Map<String, Object> row : rows) {
            Long tenantId = longValue(row.get("tenant_id"));
            if (tenantId != null) {
                stat(result, tenantId).setSupplierCount(defaultLong(row.get("supplier_count")));
            }
        }
    }

    private void fillGoodsCount(Map<Long, TenantSupplierStatDTO> result, List<Long> tenantIds) {
        // 供应商 SPU 按 tenant_id 归属；只统计 A 侧审核通过
        QueryWrapper<PlatformSpuDO> wrapper = new QueryWrapper<PlatformSpuDO>()
                .select("tenant_id", "COUNT(*) AS goods_count")
                .in("tenant_id", tenantIds)
                .in("audit_state", AuditEnum.State.SUCCESS.getCode(), AuditEnum.State.CHANNEL_PASS.getCode())
                .groupBy("tenant_id");
        List<Map<String, Object>> rows = TenantContext.callIgnore(() -> platformSpuDAO.selectMaps(wrapper));
        for (Map<String, Object> row : rows) {
            Long tenantId = longValue(row.get("tenant_id"));
            if (tenantId != null) {
                stat(result, tenantId).setGoodsCount(defaultLong(row.get("goods_count")));
            }
        }
    }

    private void fillTradeAmount(Map<Long, TenantSupplierStatDTO> result, List<Long> channelIds,
                                 Map<Long, Long> channelToTenant) {
        if (channelIds.isEmpty()) {
            return;
        }
        // P 侧订单均为支付后创建，按渠道商支付金额 channel_pay_amount 累计
        QueryWrapper<OrderDO> wrapper = new QueryWrapper<OrderDO>()
                .select("channel_id", "COALESCE(SUM(channel_pay_amount), 0) AS trade_amount")
                .in("channel_id", channelIds)
                .groupBy("channel_id");
        List<Map<String, Object>> rows = TenantContext.callIgnore(() -> orderDAO.selectMaps(wrapper));
        for (Map<String, Object> row : rows) {
            Long channelId = longValue(row.get("channel_id"));
            Long tenantId = channelId == null ? null : channelToTenant.get(channelId);
            if (tenantId != null) {
                stat(result, tenantId).setTradeAmount(money(row.get("trade_amount")));
            }
        }
    }

    private TenantSupplierStatDTO stat(Map<Long, TenantSupplierStatDTO> result, Long tenantId) {
        return result.computeIfAbsent(tenantId, this::empty);
    }

    private TenantSupplierStatDTO empty(Long tenantId) {
        TenantSupplierStatDTO dto = new TenantSupplierStatDTO();
        dto.setTenantId(tenantId);
        dto.setSupplierCount(0L);
        dto.setGoodsCount(0L);
        dto.setTradeAmount(Money.ZERO);
        return dto;
    }

    private static Long defaultLong(Object value) {
        Long number = longValue(value);
        return number == null ? 0L : number;
    }

    private static Long longValue(Object value) {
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
