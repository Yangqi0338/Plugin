package com.newzkl.platform.plugin.bi.domain.service.impl;

import com.newzkl.platform.base.common.core.model.money.Money;
import com.newzkl.platform.base.common.core.mq.model.enums.MQEnum;
import com.newzkl.platform.base.common.ddd.model.enums.account.AccountEnum;
import com.newzkl.platform.base.common.ddd.model.enums.order.OrderEnum;
import com.newzkl.platform.plugin.bi.action.job.DwsDayArchiveTask;
import com.newzkl.platform.plugin.bi.action.mq.OrderCreateBiConsumer;
import com.newzkl.platform.plugin.bi.action.mq.OrderRefundSuccessBiConsumer;
import com.newzkl.platform.plugin.bi.action.mq.StoreOpenedBiConsumer;
import com.newzkl.platform.plugin.bi.domain.adapt.repository.StatDayRepository;
import com.newzkl.platform.plugin.bi.domain.adapt.repository.StatRealtimeRepository;
import com.newzkl.platform.plugin.bi.domain.service.AdminEventDomain;
import com.newzkl.platform.plugin.bi.domain.service.SpuTagMetricEventDomain;
import com.newzkl.platform.plugin.bi.domain.service.SupplierEventDomain;
import com.newzkl.platform.plugin.bi.infrastructure.config.BiWideTableGuard;
import com.newzkl.platform.plugin.bi.infrastructure.dao.UnionWideTableDAO;
import com.newzkl.platform.plugin.bi.infrastructure.entity.BIBaseDO;
import com.newzkl.platform.plugin.bi.infrastructure.entity.admin.DwsDayGoodsSalesDO;
import com.newzkl.platform.plugin.bi.infrastructure.entity.admin.DwsDayMonthSummaryDO;
import com.newzkl.platform.plugin.bi.infrastructure.entity.admin.DwsDayOverviewDO;
import com.newzkl.platform.plugin.bi.infrastructure.entity.admin.DwsDayStoreGoodsSalesDO;
import com.newzkl.platform.plugin.bi.infrastructure.entity.admin.DwsRealtimeGoodsSalesDO;
import com.newzkl.platform.plugin.bi.infrastructure.entity.admin.DwsRealtimeMonthSummaryDO;
import com.newzkl.platform.plugin.bi.infrastructure.entity.admin.DwsRealtimeOverviewDO;
import com.newzkl.platform.plugin.bi.infrastructure.entity.admin.DwsRealtimeStoreGoodsSalesDO;
import com.newzkl.platform.plugin.bi.infrastructure.entity.admin.MonthSummaryDO;
import com.newzkl.platform.plugin.bi.infrastructure.entity.admin.OverviewDO;
import com.newzkl.platform.plugin.bi.infrastructure.entity.channel.DwsDayChannelHomeDO;
import com.newzkl.platform.plugin.bi.infrastructure.entity.channel.DwsRealtimeChannelHomeDO;
import com.newzkl.platform.plugin.bi.model.enums.BiEventType;
import com.newzkl.platform.plugin.bi.model.event.BiOrderCreatedEvent;
import com.newzkl.platform.plugin.bi.model.event.BiRefundPassEvent;
import com.newzkl.platform.plugin.bi.model.event.BiStoreOpenedEvent;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.test.util.ReflectionTestUtils;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class MmtHomeEventTest {

    @Mock
    private StatRealtimeRepository realtimeRepo;

    @Mock
    private StatDayRepository dayRepo;

    @Test
    @DisplayName("退款实体保留原主单列并注册归档")
    void refundAndArchiveTablesRegistered() {
        for (var c : List.of(DwsDayMonthSummaryDO.class, DwsRealtimeMonthSummaryDO.class)) {
            assertTrue(UnionWideTableDAO.allColumns(c).contains("original_order_id"));
            assertTrue(UnionWideTableDAO.allColumns(c).contains("member_order"));
        }
        for (var c : List.of(DwsDayOverviewDO.class, DwsRealtimeOverviewDO.class)) {
            assertTrue(UnionWideTableDAO.allColumns(c).contains("new_store_count"));
        }
        for (var c : List.of(DwsDayChannelHomeDO.class, DwsRealtimeChannelHomeDO.class)) {
            assertTrue(UnionWideTableDAO.allColumns(c).contains("member_order"));
        }
        for (var c : List.of(DwsDayGoodsSalesDO.class, DwsRealtimeGoodsSalesDO.class,
                DwsDayStoreGoodsSalesDO.class, DwsRealtimeStoreGoodsSalesDO.class)) {
            assertTrue(UnionWideTableDAO.allColumns(c).contains("member_order"));
        }
        List<Class<? extends BIBaseDO>> tables = DwsDayArchiveTask.wideTables();
        assertTrue(tables.contains(OverviewDO.class));
        assertTrue(tables.contains(MonthSummaryDO.class));
        assertDoesNotThrow(() -> new BiWideTableGuard().run(null));
    }

    @Test
    @DisplayName("正式提交缺归属时告警跳过")
    void skipsSubmittedEventWithoutAttribution() {
        AdminEventDomain adminEventDomain = mock(AdminEventDomain.class);
        OrderCreateBiConsumer consumer = new OrderCreateBiConsumer();
        ReflectionTestUtils.setField(consumer, "adminEventDomain", adminEventDomain);
        BiOrderCreatedEvent missingStore = submittedEvent();
        missingStore.setStoreId(null);
        BiOrderCreatedEvent missingChannel = submittedEvent();
        missingChannel.setChannelId(null);
        BiOrderCreatedEvent missingTime = submittedEvent();
        missingTime.setOccurredAt(null);
        BiOrderCreatedEvent missingAmount = submittedEvent();
        missingAmount.setAmount(null);

        consumer.remoteProcess(missingStore, Map.of());
        consumer.remoteProcess(missingChannel, Map.of());
        consumer.remoteProcess(missingTime, Map.of());
        consumer.remoteProcess(missingAmount, Map.of());

        verifyNoInteractions(adminEventDomain);
    }

    @Test
    @DisplayName("正式提交携带完整归属时写入订单创建事实")
    void writesSubmittedFactWhenComplete() {
        AdminEventDomain adminEventDomain = mock(AdminEventDomain.class);
        OrderCreateBiConsumer consumer = new OrderCreateBiConsumer();
        ReflectionTestUtils.setField(consumer, "adminEventDomain", adminEventDomain);
        BiOrderCreatedEvent event = submittedEvent();
        LocalDateTime occurredAt = event.getOccurredAt();
        Money amount = event.getAmount();

        consumer.remoteProcess(event, Map.of(MQEnum.LOCAL_MESSAGE_ID_KEY, "evt-submit"));

        verify(adminEventDomain).onOrderCreated(AccountEnum.Client.ADMIN, 100L, amount, occurredAt, "evt-submit");
    }

    @Test
    @DisplayName("事件重投按事件ID去重且迟到事件落对应业务日日表")
    void deduplicatesRedeliveryAndRoutesLateEventToDayTable() {
        List<BIBaseDO> realtimeRows = new ArrayList<>();
        List<Map.Entry<BIBaseDO, LocalDate>> dayRows = new ArrayList<>();
        Set<String> realtimeKeys = new HashSet<>();
        Set<String> dayKeys = new HashSet<>();
        when(realtimeRepo.insert(any(BIBaseDO.class))).thenAnswer(invocation -> {
            BIBaseDO entity = invocation.getArgument(0);
            if (!realtimeKeys.add(entity.getClass().getSimpleName() + ":" + entity.getEventId())) {
                return 0;
            }
            realtimeRows.add(entity);
            return 1;
        });
        when(dayRepo.insert(any(BIBaseDO.class), any(LocalDate.class))).thenAnswer(invocation -> {
            BIBaseDO entity = invocation.getArgument(0);
            if (!dayKeys.add(entity.getClass().getSimpleName() + ":" + entity.getEventId())) {
                return 0;
            }
            dayRows.add(Map.entry(entity, invocation.getArgument(1)));
            return 1;
        });
        AdminEventDomainImpl domain = new AdminEventDomainImpl(new BiEventWriteDomainImpl(realtimeRepo, dayRepo));
        LocalDateTime now = LocalDateTime.now();

        domain.onOrderCreated(AccountEnum.Client.ADMIN, 100L, Money.of(10000L), now, "evt-same");
        domain.onOrderCreated(AccountEnum.Client.ADMIN, 100L, Money.of(10000L), now, "evt-same");
        List<OverviewDO> realtimeOverviews = realtimeRows.stream()
                .filter(OverviewDO.class::isInstance).map(OverviewDO.class::cast).toList();
        assertEquals(1, realtimeOverviews.size());
        assertEquals(10000L, realtimeOverviews.getFirst().getGmv().getCent());

        LocalDateTime yesterday = now.minusDays(1);
        domain.onOrderCreated(AccountEnum.Client.ADMIN, 101L, Money.of(5000L), yesterday, "evt-late");
        List<Map.Entry<BIBaseDO, LocalDate>> dayOverviews = dayRows.stream()
                .filter(entry -> entry.getKey() instanceof OverviewDO).toList();
        assertEquals(1, dayOverviews.size());
        assertEquals(yesterday.toLocalDate(), dayOverviews.getFirst().getValue());
        assertEquals(5000L, ((OverviewDO) dayOverviews.getFirst().getKey()).getGmv().getCent());
    }

    @Test
    @DisplayName("同一原单多次退款按退款单各计一次金额且重投不累加")
    void recordsMultipleRefundsWithOriginalOrderAndIdempotency() {
        List<BIBaseDO> storedRows = new ArrayList<>();
        Set<String> eventIds = new HashSet<>();
        when(realtimeRepo.insert(any(BIBaseDO.class))).thenAnswer(invocation -> {
            BIBaseDO entity = invocation.getArgument(0);
            if (!eventIds.add(entity.getEventId())) {
                return 0;
            }
            storedRows.add(entity);
            return 1;
        });
        when(dayRepo.insert(any(BIBaseDO.class), any(LocalDate.class))).thenAnswer(invocation -> {
            BIBaseDO entity = invocation.getArgument(0);
            if (!eventIds.add(entity.getEventId())) {
                return 0;
            }
            storedRows.add(entity);
            return 1;
        });
        AdminEventDomainImpl domain = new AdminEventDomainImpl(new BiEventWriteDomainImpl(realtimeRepo, dayRepo));
        LocalDateTime today = LocalDateTime.now();
        LocalDateTime yesterday = today.minusDays(1);

        domain.onRefundPass(AccountEnum.Client.ADMIN, 201L, 100L, Money.of(1000L),
                OrderEnum.OrderType.MEMBER, yesterday, "refund-1");
        domain.onRefundPass(AccountEnum.Client.ADMIN, 202L, 100L, Money.of(1500L),
                OrderEnum.OrderType.MEMBER, today, "refund-2");
        domain.onRefundPass(AccountEnum.Client.ADMIN, 202L, 100L, Money.of(1500L),
                OrderEnum.OrderType.MEMBER, today, "refund-2");

        assertEquals(2, storedRows.size());
        long total = storedRows.stream().map(row -> ((MonthSummaryDO) row).getRefundAmount().getCent())
                .mapToLong(Long::longValue).sum();
        assertEquals(2500L, total);
        assertTrue(storedRows.stream().map(row -> ((MonthSummaryDO) row).getOriginalOrderId())
                .allMatch(orderId -> Long.valueOf(100L).equals(orderId)));
        assertTrue(storedRows.stream().map(row -> ((MonthSummaryDO) row).getMemberOrder())
                .allMatch(Boolean.TRUE::equals));
    }

    @Test
    @DisplayName("渠道商采购单退款标记为非会员订单")
    void marksChannelProcurementRefundAsNonMemberOrder() {
        List<BIBaseDO> storedRows = new ArrayList<>();
        when(realtimeRepo.insert(any(BIBaseDO.class))).thenAnswer(invocation -> {
            storedRows.add(invocation.getArgument(0));
            return 1;
        });
        AdminEventDomainImpl domain = new AdminEventDomainImpl(new BiEventWriteDomainImpl(realtimeRepo, dayRepo));

        domain.onRefundPass(AccountEnum.Client.ADMIN, 203L, 101L, Money.of(700L),
                OrderEnum.OrderType.CHANNEL, LocalDateTime.now(), "refund-channel");

        assertEquals(1, storedRows.size());
        assertEquals(Boolean.FALSE, ((MonthSummaryDO) storedRows.getFirst()).getMemberOrder());
    }

    @Test
    @DisplayName("退款消费者向管理端透传订单类型")
    void refundConsumerForwardsOrderType() {
        AdminEventDomain adminEventDomain = mock(AdminEventDomain.class);
        SupplierEventDomain supplierEventDomain = mock(SupplierEventDomain.class);
        SpuTagMetricEventDomain spuTagMetricEventDomain = mock(SpuTagMetricEventDomain.class);
        OrderRefundSuccessBiConsumer consumer = new OrderRefundSuccessBiConsumer(adminEventDomain,
                supplierEventDomain, spuTagMetricEventDomain);
        LocalDateTime occurredAt = LocalDateTime.of(2026, 12, 15, 10, 0);
        BiRefundPassEvent event = new BiRefundPassEvent();
        event.setId(201L);
        event.setOrderId(100L);
        event.setRefundAmount(Money.of(1000L));
        event.setOrderType(OrderEnum.OrderType.CHANNEL);
        event.setOccurredAt(occurredAt);

        consumer.remoteProcess(event, Map.of(MQEnum.LOCAL_MESSAGE_ID_KEY, "refund-evt"));

        verify(adminEventDomain).onRefundPass(AccountEnum.Client.ADMIN, 201L, 100L, Money.of(1000L),
                OrderEnum.OrderType.CHANNEL, occurredAt, "refund-evt");
    }

    @Test
    @DisplayName("退款缺原主单时保留金额并告警")
    void keepsRefundAmountWhenOriginalOrderMissing() {
        List<BIBaseDO> storedRows = new ArrayList<>();
        when(realtimeRepo.insert(any(BIBaseDO.class))).thenAnswer(invocation -> {
            storedRows.add(invocation.getArgument(0));
            return 1;
        });
        AdminEventDomainImpl domain = new AdminEventDomainImpl(new BiEventWriteDomainImpl(realtimeRepo, dayRepo));

        domain.onRefundPass(AccountEnum.Client.ADMIN, 201L, null, Money.of(1000L),
                OrderEnum.OrderType.MEMBER, LocalDateTime.now(), "refund-gap");

        assertEquals(1, storedRows.size());
        assertNull(((MonthSummaryDO) storedRows.getFirst()).getOriginalOrderId());
        assertEquals(Boolean.TRUE, ((MonthSummaryDO) storedRows.getFirst()).getMemberOrder());
    }

    @Test
    @DisplayName("门店开业消费者向管理端透传门店与事件ID")
    void storeOpenedConsumerForwardsEvent() {
        AdminEventDomain adminEventDomain = mock(AdminEventDomain.class);
        StoreOpenedBiConsumer consumer = new StoreOpenedBiConsumer(adminEventDomain);
        LocalDateTime occurredAt = LocalDateTime.now();
        BiStoreOpenedEvent event = new BiStoreOpenedEvent(30L, 20L, occurredAt);

        consumer.remoteProcess(event, Map.of(MQEnum.LOCAL_MESSAGE_ID_KEY, "store-open-1"));

        verify(adminEventDomain).onStoreOpened(AccountEnum.Client.ADMIN, 30L, occurredAt, "store-open-1");
    }

    @Test
    @DisplayName("门店开业写入新增门店事实并按事件ID幂等")
    void storeOpenedWritesNewStoreFactAndIsIdempotent() {
        List<BIBaseDO> storedRows = new ArrayList<>();
        Set<String> eventIds = new HashSet<>();
        when(realtimeRepo.insert(any(BIBaseDO.class))).thenAnswer(invocation -> {
            BIBaseDO entity = invocation.getArgument(0);
            if (!eventIds.add(entity.getEventId())) {
                return 0;
            }
            storedRows.add(entity);
            return 1;
        });
        AdminEventDomainImpl domain = new AdminEventDomainImpl(new BiEventWriteDomainImpl(realtimeRepo, dayRepo));
        LocalDateTime occurredAt = LocalDateTime.now();

        domain.onStoreOpened(AccountEnum.Client.ADMIN, 30L, occurredAt, "store-open-1");
        domain.onStoreOpened(AccountEnum.Client.ADMIN, 30L, occurredAt, "store-open-1");

        assertEquals(1, storedRows.size());
        OverviewDO overview = (OverviewDO) storedRows.getFirst();
        assertEquals(1, overview.getNewStoreCount());
        assertEquals(30L, overview.getFactId());
        assertEquals(BiEventType.STORE_ENTER, overview.getEventType());
    }

    @Test
    @DisplayName("门店开业消费者缺门店主键时跳过")
    void storeOpenedConsumerSkipsMissingStoreId() {
        AdminEventDomain adminEventDomain = mock(AdminEventDomain.class);
        StoreOpenedBiConsumer consumer = new StoreOpenedBiConsumer(adminEventDomain);

        consumer.remoteProcess(new BiStoreOpenedEvent(null, 20L, LocalDateTime.now()),
                Map.of(MQEnum.LOCAL_MESSAGE_ID_KEY, "store-open-missing"));
        consumer.remoteProcess(null, Map.of(MQEnum.LOCAL_MESSAGE_ID_KEY, "store-open-null"));

        verifyNoInteractions(adminEventDomain);
    }

    private BiOrderCreatedEvent submittedEvent() {
        BiOrderCreatedEvent event = new BiOrderCreatedEvent();
        event.setOrderId(100L);
        event.setChannelId(20L);
        event.setStoreId(30L);
        event.setAmount(Money.of(10000L));
        event.setOccurredAt(LocalDateTime.now());
        return event;
    }
}
