package com.newzkl.platform.plugin.bi.domain.service.impl;

import com.newzkl.platform.plugin.bi.domain.adapt.repository.SpuTagOrderFactRepository;
import com.newzkl.platform.plugin.bi.model.dto.tag.SpuTagOrderFactDTO;
import com.newzkl.platform.plugin.bi.model.event.BiOrderGoodsSoldEvent;
import com.newzkl.platform.plugin.bi.model.event.BiOrderGoodsSoldItem;
import com.newzkl.platform.plugin.bi.model.event.BiRefundPassEvent;
import com.newzkl.platform.plugin.bi.model.event.BiRefundStateEvent;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class SpuTagMetricEventDomainTest {
    @Mock
    private SpuTagOrderFactRepository factRepository;
    @InjectMocks
    private SpuTagMetricEventDomainImpl domain;

    @Test
    void payMergesSameSpuAndWritesOneFactPerSpu() {
        domain.onOrderPaid(payEvent());

        ArgumentCaptor<SpuTagOrderFactDTO> captor = ArgumentCaptor.forClass(SpuTagOrderFactDTO.class);
        verify(factRepository, times(2)).insertIgnore(captor.capture());
        assertEquals(3, captor.getAllValues().stream()
                .filter(fact -> fact.getSpuId() == 10L)
                .findFirst().orElseThrow().getOrderedCount());
        assertEquals(1, captor.getAllValues().stream()
                .filter(fact -> fact.getSpuId() == 20L)
                .findFirst().orElseThrow().getOrderedCount());
        assertEquals(LocalDate.of(2026, 11, 10), captor.getAllValues().getFirst().getBizDate());
    }

    @Test
    void refundAccumulatesPerSpuItem() {
        domain.onRefundPass(refundEvent());

        verify(factRepository).addRefundedCount(1L, 10L, 2);
        verify(factRepository).addRefundedCount(1L, 20L, 1);
    }

    @Test
    void refundStateApplyAndCancelUpdateStatus() {
        domain.onRefundState(refundStateEvent(), false);
        domain.onRefundState(refundStateEvent(), true);

        verify(factRepository).updateAfterSale(1L, 10L, 1, LocalDate.of(2026, 11, 10));
        verify(factRepository).updateAfterSale(1L, 10L, 0, null);
    }

    private BiOrderGoodsSoldEvent payEvent() {
        BiOrderGoodsSoldEvent event = new BiOrderGoodsSoldEvent();
        event.setOrderId(1L);
        event.setOrderNo("NO-1");
        event.setOccurredAt(LocalDateTime.of(2026, 11, 10, 12, 0));
        event.setOrderItemList(List.of(item(10L, 1), item(10L, 2), item(20L, 1)));
        return event;
    }

    private BiOrderGoodsSoldItem item(Long spuId, Integer count) {
        BiOrderGoodsSoldItem item = new BiOrderGoodsSoldItem();
        item.setSpuId(spuId);
        item.setCount(count);
        return item;
    }

    private BiRefundPassEvent refundEvent() {
        BiRefundPassEvent event = new BiRefundPassEvent();
        event.setOrderId(1L);
        BiRefundPassEvent.BiRefundItem first = new BiRefundPassEvent.BiRefundItem();
        first.setSpuId(10L);
        first.setCount(2);
        BiRefundPassEvent.BiRefundItem second = new BiRefundPassEvent.BiRefundItem();
        second.setSpuId(20L);
        second.setCount(1);
        event.setItem(List.of(first, second));
        return event;
    }

    private BiRefundStateEvent refundStateEvent() {
        BiRefundStateEvent event = new BiRefundStateEvent();
        event.setOrderId(1L);
        event.setSpuIds(List.of(10L, 10L));
        event.setOccurredAt(LocalDateTime.of(2026, 11, 10, 13, 0));
        return event;
    }
}
