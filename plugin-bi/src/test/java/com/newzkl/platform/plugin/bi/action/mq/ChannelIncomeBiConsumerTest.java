package com.newzkl.platform.plugin.bi.action.mq;

import com.newzkl.platform.base.common.core.model.money.Money;
import com.newzkl.platform.base.common.core.mq.model.enums.MQEnum;
import com.newzkl.platform.base.common.ddd.model.enums.account.AccountEnum;
import com.newzkl.platform.base.common.ddd.model.enums.order.OrderEnum;
import com.newzkl.platform.plugin.bi.domain.service.ChannelEventDomain;
import com.newzkl.platform.plugin.bi.domain.service.impl.ChannelEventDomainImpl;
import com.newzkl.platform.plugin.bi.infrastructure.entity.channel.ChannelHomeDO;
import com.newzkl.platform.plugin.bi.model.enums.BiEventType;
import com.newzkl.platform.plugin.bi.model.event.BiChannelIncomeEvent;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.test.util.ReflectionTestUtils;

import java.time.LocalDateTime;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class ChannelIncomeBiConsumerTest {

    @Mock
    private ChannelEventDomain channelEventDomain;

    @Mock
    private com.newzkl.platform.plugin.bi.domain.service.BiEventWriteDomain eventWriteDomain;

    @Test
    void delegatesChannelIncomeWithEventId() {
        ChannelIncomeBiConsumer consumer = new ChannelIncomeBiConsumer();
        ReflectionTestUtils.setField(consumer, "channelEventDomain", channelEventDomain);
        LocalDateTime occurredAt = LocalDateTime.of(2026, 12, 3, 9, 0);
        BiChannelIncomeEvent message = new BiChannelIncomeEvent();
        message.setAccountId(10L);
        message.setOrderId(100L);
        message.setSettleOrderNo("S100");
        message.setAmount(Money.of(10000L));
        message.setOrderType(OrderEnum.OrderType.MEMBER);
        message.setOccurredAt(occurredAt);

        consumer.remoteProcess(message, Map.of(MQEnum.LOCAL_MESSAGE_ID_KEY, "evt-1"));

        verify(channelEventDomain).onIncome(AccountEnum.Client.CHANNEL, 100L, "S100", 10L,
                Money.of(10000L), OrderEnum.OrderType.MEMBER, occurredAt, "evt-1");
    }

    @Test
    void skipsIncomeWithoutChannelAccount() {
        ChannelEventDomainImpl domain = new ChannelEventDomainImpl(eventWriteDomain);

        domain.onIncome(AccountEnum.Client.CHANNEL, 100L, "S100", null, Money.of(10000L),
                OrderEnum.OrderType.MEMBER, LocalDateTime.of(2026, 12, 3, 9, 0), "evt-2");

        verifyNoInteractions(eventWriteDomain);
    }

    @Test
    void writesChannelIncomeFact() {
        ChannelEventDomainImpl domain = new ChannelEventDomainImpl(eventWriteDomain);
        LocalDateTime occurredAt = LocalDateTime.of(2026, 12, 3, 9, 0);
        when(eventWriteDomain.write(any(), eq(AccountEnum.Client.CHANNEL), eq(10L), eq(100L),
                eq(BiEventType.CHANNEL_INCOME), eq(occurredAt), eq("evt-3"))).thenReturn(true);
        ArgumentCaptor<ChannelHomeDO> rowCaptor = ArgumentCaptor.forClass(ChannelHomeDO.class);

        domain.onIncome(AccountEnum.Client.CHANNEL, 100L, "S100", 10L, Money.of(6000L),
                OrderEnum.OrderType.MEMBER, occurredAt, "evt-3");

        verify(eventWriteDomain).write(rowCaptor.capture(), eq(AccountEnum.Client.CHANNEL), eq(10L),
                eq(100L), eq(BiEventType.CHANNEL_INCOME), eq(occurredAt), eq("evt-3"));
        assertEquals(Boolean.TRUE, rowCaptor.getValue().getMemberOrder());
    }

    @Test
    void marksChannelProcurementIncomeAsNonMemberOrder() {
        ChannelEventDomainImpl domain = new ChannelEventDomainImpl(eventWriteDomain);
        LocalDateTime occurredAt = LocalDateTime.of(2026, 12, 3, 9, 0);
        ArgumentCaptor<ChannelHomeDO> rowCaptor = ArgumentCaptor.forClass(ChannelHomeDO.class);
        when(eventWriteDomain.write(any(), eq(AccountEnum.Client.CHANNEL), eq(10L), eq(100L),
                eq(BiEventType.CHANNEL_INCOME), eq(occurredAt), eq("evt-4"))).thenReturn(true);

        domain.onIncome(AccountEnum.Client.CHANNEL, 100L, "S100", 10L, Money.of(7000L),
                OrderEnum.OrderType.CHANNEL, occurredAt, "evt-4");

        verify(eventWriteDomain).write(rowCaptor.capture(), eq(AccountEnum.Client.CHANNEL), eq(10L),
                eq(100L), eq(BiEventType.CHANNEL_INCOME), eq(occurredAt), eq("evt-4"));
        assertEquals(Boolean.FALSE, rowCaptor.getValue().getMemberOrder());
    }
}
