package com.newzkl.platform.plugin.bi.domain.service.impl;

import com.newzkl.platform.base.biz.content.domain.video.VideoDomain;
import com.newzkl.platform.base.common.core.model.constants.TokenConstants;
import com.newzkl.platform.base.common.core.utils.spring.SecurityContextHolder;
import com.newzkl.platform.base.common.ddd.model.enums.account.AccountEnum;
import com.newzkl.platform.plugin.bi.domain.adapt.api.StoreContextApi;
import com.newzkl.platform.plugin.bi.domain.adapt.api.SupplierGoodsApi;
import com.newzkl.platform.plugin.bi.domain.service.BiEventWriteDomain;
import com.newzkl.platform.plugin.bi.infrastructure.entity.BIBaseDO;
import com.newzkl.platform.plugin.bi.infrastructure.entity.supplier.UvDO;
import com.newzkl.platform.plugin.bi.model.enums.BiClientEventType;
import com.newzkl.platform.plugin.bi.model.enums.BiEventType;
import com.newzkl.platform.plugin.bi.model.req.BiEventReportReq;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.time.LocalDateTime;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
@DisplayName("客户端 BI 事件领域")
class BiClientEventDomainImplTest {

    private static final Long SPU_ID = 100L;
    private static final Long SUPPLIER_ID = 11L;
    private static final Long VISITOR_ID = 9L;
    private static final LocalDateTime OCCURRED_AT = LocalDateTime.of(2025, 3, 1, 10, 30);

    @Mock
    private SupplierGoodsApi supplierGoodsApi;

    @Mock
    private StoreContextApi storeContextApi;

    @Mock
    private BiEventWriteDomain eventWriteDomain;

    @Mock
    private VideoDomain videoDomain;

    private BiClientEventDomainImpl domain;

    @BeforeEach
    void setUp() {
        SecurityContextHolder.set(TokenConstants.DETAILS_CLIENT, AccountEnum.Client.USER.getCode());
        SecurityContextHolder.set(TokenConstants.DETAILS_ACCOUNT_ID, String.valueOf(VISITOR_ID));
        domain = new BiClientEventDomainImpl(supplierGoodsApi, storeContextApi, eventWriteDomain, videoDomain);
    }

    @Test
    @DisplayName("商品详情访问写供应商访客 UV")
    void shouldWriteVisitUv() {
        when(supplierGoodsApi.supplierId(SPU_ID)).thenReturn(SUPPLIER_ID);

        BiEventReportReq req = new BiEventReportReq();
        req.setEventType(BiClientEventType.GOODS_VISIT);
        req.setEventGroup(com.newzkl.platform.plugin.bi.model.enums.BiClientEventGroup.GOODS);
        req.setSpuId(SPU_ID);
        req.setEventTime(OCCURRED_AT);
        domain.report(req);

        ArgumentCaptor<BIBaseDO> entityCaptor = ArgumentCaptor.forClass(BIBaseDO.class);
        ArgumentCaptor<Long> factIdCaptor = ArgumentCaptor.forClass(Long.class);
        ArgumentCaptor<BiEventType> eventTypeCaptor = ArgumentCaptor.forClass(BiEventType.class);
        ArgumentCaptor<String> eventIdCaptor = ArgumentCaptor.forClass(String.class);
        verify(eventWriteDomain).write(entityCaptor.capture(), eq(AccountEnum.Client.SUPPLIER), eq(SUPPLIER_ID),
                factIdCaptor.capture(), eventTypeCaptor.capture(), eq(OCCURRED_AT), eventIdCaptor.capture());
        UvDO uv = (UvDO) entityCaptor.getValue();
        assertEquals(String.valueOf(VISITOR_ID), uv.getObjectId());
        assertEquals("2025-03-01", uv.getStatDate());
        assertEquals(SPU_ID, factIdCaptor.getValue());
        assertEquals(BiEventType.SUPPLIER_UV_VISIT, eventTypeCaptor.getValue());
        assertEquals("visit:11:2025-03-01:9", eventIdCaptor.getValue());
    }

    @Test
    @DisplayName("商品无供应商归属不写 UV")
    void shouldSkipWhenSupplierMissing() {
        when(supplierGoodsApi.supplierId(SPU_ID)).thenReturn(null);

        BiEventReportReq req = new BiEventReportReq();
        req.setEventType(BiClientEventType.GOODS_VISIT);
        req.setEventGroup(com.newzkl.platform.plugin.bi.model.enums.BiClientEventGroup.GOODS);
        req.setSpuId(SPU_ID);
        req.setEventTime(OCCURRED_AT);
        domain.report(req);

        verifyNoInteractions(eventWriteDomain);
    }
}
