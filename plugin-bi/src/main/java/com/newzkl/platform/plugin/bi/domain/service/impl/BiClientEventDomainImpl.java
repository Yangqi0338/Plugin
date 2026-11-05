package com.newzkl.platform.plugin.bi.domain.service.impl;

import com.newzkl.platform.base.common.core.model.exception.BaseErrorCode;
import com.newzkl.platform.base.common.core.model.exception.ThrowsException;
import com.newzkl.platform.base.common.ddd.model.auth.SecurityUtils;
import com.newzkl.platform.base.common.ddd.model.enums.account.AccountEnum;
import com.newzkl.platform.plugin.bi.domain.adapt.api.SupplierGoodsApi;
import com.newzkl.platform.plugin.bi.domain.service.BiClientEventDomain;
import com.newzkl.platform.plugin.bi.domain.service.BiEventWriteDomain;
import com.newzkl.platform.plugin.bi.infrastructure.entity.supplier.UvDO;
import com.newzkl.platform.plugin.bi.model.enums.BiClientEventType;
import com.newzkl.platform.plugin.bi.model.enums.BiEventType;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import java.time.LocalDateTime;

/**
 * 客户端 BI 事件领域实现
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class BiClientEventDomainImpl implements BiClientEventDomain {

    private final SupplierGoodsApi supplierGoodsApi;

    private final BiEventWriteDomain eventWriteDomain;

    @Override
    public void report(BiClientEventType eventType, Long spuId, Long visitorId, LocalDateTime occurredAt) {
        if (eventType == BiClientEventType.GOODS_VISIT) {
            onGoodsVisit(spuId, visitorId, occurredAt);
        }
    }

    /**
     * 商品详情访问: 按 SPU 归属供应商写访客 UV
     */
    private void onGoodsVisit(Long spuId, Long visitorId, LocalDateTime occurredAt) {
        AccountEnum.Client client = SecurityUtils.getClient();
        ThrowsException.isFalse(client==AccountEnum.Client.USER, BaseErrorCode.PARAM, "上报身份异常");
        Long supplierId = supplierGoodsApi.supplierId(spuId);
        if (supplierId == null) {
            log.warn("[BI][client-event] 商品无供应商归属, 跳过访客 UV: spuId={}", spuId);
            return;
        }
        String statDate = occurredAt.toLocalDate().toString();
        UvDO uv = new UvDO();
        uv.setObjectId(String.valueOf(visitorId));
        uv.setStatDate(statDate);
        eventWriteDomain.write(uv, AccountEnum.Client.SUPPLIER, supplierId, spuId,
                BiEventType.SUPPLIER_UV_VISIT, occurredAt,
                "visit:" + supplierId + ":" + statDate + ":" + visitorId);
    }
}
