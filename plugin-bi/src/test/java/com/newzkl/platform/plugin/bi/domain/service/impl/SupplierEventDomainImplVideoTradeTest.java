package com.newzkl.platform.plugin.bi.domain.service.impl;

import com.newzkl.platform.base.biz.content.domain.video.VideoDomain;
import com.newzkl.platform.base.biz.content.model.entity.VideoStatContextDTO;
import com.newzkl.platform.base.common.core.model.money.Money;
import com.newzkl.platform.base.common.ddd.model.enums.account.AccountEnum;
import com.newzkl.platform.plugin.bi.domain.service.BiEventWriteDomain;
import com.newzkl.platform.plugin.bi.infrastructure.entity.BIBaseDO;
import com.newzkl.platform.plugin.bi.infrastructure.entity.supplier.VideoMaterialDO;
import com.newzkl.platform.plugin.bi.model.enums.BiEventType;
import com.newzkl.platform.plugin.bi.model.event.BiOrderGoodsSoldEvent;
import com.newzkl.platform.plugin.bi.model.event.BiOrderGoodsSoldItem;
import com.newzkl.platform.plugin.bi.model.event.BiRefundPassEvent;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.time.LocalDateTime;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class SupplierEventDomainImplVideoTradeTest {

    private static final long SUPPLIER_ID = 11L;
    private static final long VIDEO_ID = 77L;
    private static final long MATERIAL_ID = 55L;
    private static final LocalDateTime OCCURRED_AT = LocalDateTime.of(2025, 3, 1, 10, 30);

    @Mock
    private BiEventWriteDomain eventWriteDomain;
    @Mock
    private VideoDomain videoDomain;

    private SupplierEventDomainImpl domain;

    @BeforeEach
    void setUp() {
        domain = new SupplierEventDomainImpl(eventWriteDomain, videoDomain);
        when(videoDomain.statContext(VIDEO_ID)).thenReturn(context());
    }

    @Test
    void paidVideoOrderWritesDealCountAndPaidAmountOnce() {
        BiOrderGoodsSoldEvent event = new BiOrderGoodsSoldEvent();
        event.setOrderId(100L);
        event.setVideoId(VIDEO_ID);
        event.setPayAmount(Money.of(12300));
        event.setOccurredAt(OCCURRED_AT);
        BiOrderGoodsSoldItem item = new BiOrderGoodsSoldItem();
        item.setSkuOrderId(1001L);
        item.setSpuId(9L);
        item.setSupplierId(SUPPLIER_ID);
        item.setSupplierAmount(Money.of(10000));
        item.setCount(1);
        event.setOrderItemList(List.of(item));

        domain.onOrderPaySuccess(event, "evt-video");

        VideoMaterialDO row = captureVideoRow(BiEventType.VIDEO_ORDER_PAY, "evt-video:video-pay");
        assertThat(row.getVideoId()).isEqualTo(VIDEO_ID);
        assertThat(row.getMaterialId()).isEqualTo(MATERIAL_ID);
        assertThat(row.getDealOrderCount()).isEqualTo(1L);
        assertThat(row.getPayAmount()).isEqualTo(Money.of(12300));
        assertThat(row.getAttributedPayAmount()).isEqualTo(Money.of(12300));
    }

    @Test
    void refundVideoOrderWritesActualRefundAmount() {
        BiRefundPassEvent event = new BiRefundPassEvent();
        event.setId(200L);
        event.setOrderId(100L);
        event.setVideoId(VIDEO_ID);
        event.setSupplierId(SUPPLIER_ID);
        event.setRefundAmount(Money.of(2300));
        event.setOccurredAt(OCCURRED_AT);

        domain.onOrderRefundSuccess(event, "evt-refund");

        VideoMaterialDO row = captureVideoRow(BiEventType.VIDEO_ORDER_REFUND, "evt-refund:video-refund");
        assertThat(row.getVideoId()).isEqualTo(VIDEO_ID);
        assertThat(row.getMaterialId()).isEqualTo(MATERIAL_ID);
        assertThat(row.getRefundAmount()).isEqualTo(Money.of(2300));
    }

    private VideoMaterialDO captureVideoRow(BiEventType eventType, String eventId) {
        ArgumentCaptor<BIBaseDO> captor = ArgumentCaptor.forClass(BIBaseDO.class);
        verify(eventWriteDomain).write(captor.capture(), eq(AccountEnum.Client.SUPPLIER), eq(SUPPLIER_ID),
                eq(100L), eq(eventType), eq(OCCURRED_AT), eq(eventId));
        return (VideoMaterialDO) captor.getValue();
    }

    private VideoStatContextDTO context() {
        VideoStatContextDTO context = new VideoStatContextDTO();
        context.setVideoId(VIDEO_ID);
        context.setMaterialId(MATERIAL_ID);
        context.setSupplierId(SUPPLIER_ID);
        return context;
    }
}
