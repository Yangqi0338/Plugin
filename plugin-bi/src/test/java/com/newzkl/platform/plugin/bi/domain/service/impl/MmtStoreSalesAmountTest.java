package com.newzkl.platform.plugin.bi.domain.service.impl;

import com.newzkl.platform.base.common.core.model.money.Money;
import com.newzkl.platform.base.common.core.mq.model.enums.MQEnum;
import com.newzkl.platform.base.common.ddd.model.enums.account.AccountEnum;
import com.newzkl.platform.plugin.bi.action.mq.OrderPaySuccessBiConsumer;
import com.newzkl.platform.plugin.bi.domain.adapt.repository.StatDayRepository;
import com.newzkl.platform.plugin.bi.domain.adapt.repository.StatRealtimeRepository;
import com.newzkl.platform.plugin.bi.domain.service.BiEventWriteDomain;
import com.newzkl.platform.plugin.bi.domain.service.GoodsSalesEventDomain;
import com.newzkl.platform.plugin.bi.domain.service.SpuTagMetricEventDomain;
import com.newzkl.platform.plugin.bi.domain.service.StoreFlowEventDomain;
import com.newzkl.platform.plugin.bi.domain.service.SupplierEventDomain;
import com.newzkl.platform.plugin.bi.infrastructure.dao.UnionWideTableDAO;
import com.newzkl.platform.plugin.bi.infrastructure.entity.BIBaseDO;
import com.newzkl.platform.plugin.bi.infrastructure.entity.admin.DwsDayStoreGoodsSalesDO;
import com.newzkl.platform.plugin.bi.infrastructure.entity.admin.DwsRealtimeStoreGoodsSalesDO;
import com.newzkl.platform.plugin.bi.infrastructure.entity.admin.StoreGoodsSalesDO;
import com.newzkl.platform.plugin.bi.model.event.BiOrderGoodsSoldEvent;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class MmtStoreSalesAmountTest {

    @Mock
    private StatRealtimeRepository realtimeRepo;

    @Mock
    private StatDayRepository dayRepo;

    @Test
    void storeSalesEntitiesExposePayAmountColumns() {
        assertTrue(UnionWideTableDAO.allColumns(DwsRealtimeStoreGoodsSalesDO.class).contains("pay_amount"));
        assertTrue(UnionWideTableDAO.allColumns(DwsDayStoreGoodsSalesDO.class).contains("pay_amount"));
        assertTrue(UnionWideTableDAO.allColumns(DwsRealtimeStoreGoodsSalesDO.class).contains("member_order"));
        assertTrue(UnionWideTableDAO.allColumns(DwsDayStoreGoodsSalesDO.class).contains("member_order"));
    }

    @Test
    void todayAndHistoryRowsRetainSameStoreSalesAmount() {
        BiEventWriteDomain writeDomain = new BiEventWriteDomainImpl(realtimeRepo, dayRepo);
        when(realtimeRepo.insert(any())).thenReturn(1);
        when(dayRepo.insert(any(), any())).thenReturn(1);
        LocalDateTime today = LocalDate.now().atTime(10, 0);
        LocalDateTime yesterday = today.minusDays(1);

        StoreGoodsSalesDO todayRow = storeRow(today, "evt-today");
        StoreGoodsSalesDO historyRow = storeRow(yesterday, "evt-yesterday");
        writeDomain.write(todayRow, AccountEnum.Client.ADMIN, null, 100L,
                com.newzkl.platform.plugin.bi.model.enums.BiEventType.ADMIN_STORE_GOODS_SOLD, today, "evt-today");
        writeDomain.write(historyRow, AccountEnum.Client.ADMIN, null, 100L,
                com.newzkl.platform.plugin.bi.model.enums.BiEventType.ADMIN_STORE_GOODS_SOLD,
                yesterday, "evt-yesterday");

        ArgumentCaptor<BIBaseDO> realtimeCaptor = ArgumentCaptor.forClass(BIBaseDO.class);
        verify(realtimeRepo).insert(realtimeCaptor.capture());
        StoreGoodsSalesDO realtimeRow = (StoreGoodsSalesDO) realtimeCaptor.getValue();
        assertEquals(1200L, realtimeRow.getPayAmount().getCent());
        assertEquals(Boolean.TRUE, realtimeRow.getMemberOrder());
        ArgumentCaptor<BIBaseDO> dayCaptor = ArgumentCaptor.forClass(BIBaseDO.class);
        verify(dayRepo).insert(dayCaptor.capture(), eq(yesterday.toLocalDate()));
        StoreGoodsSalesDO dayRow = (StoreGoodsSalesDO) dayCaptor.getValue();
        assertEquals(1200L, dayRow.getPayAmount().getCent());
    }

    @Test
    void paySuccessConsumerWritesAdminGoodsAndStoreSales() {
        SupplierEventDomain supplierEventDomain = org.mockito.Mockito.mock(SupplierEventDomain.class);
        SpuTagMetricEventDomain spuTagMetricEventDomain = org.mockito.Mockito.mock(SpuTagMetricEventDomain.class);
        GoodsSalesEventDomain goodsSalesEventDomain = org.mockito.Mockito.mock(GoodsSalesEventDomain.class);
        StoreFlowEventDomain storeFlowEventDomain = org.mockito.Mockito.mock(StoreFlowEventDomain.class);
        OrderPaySuccessBiConsumer consumer = new OrderPaySuccessBiConsumer(supplierEventDomain,
                spuTagMetricEventDomain, goodsSalesEventDomain, storeFlowEventDomain);
        BiOrderGoodsSoldEvent event = new BiOrderGoodsSoldEvent();
        event.setOrderId(100L);

        consumer.remoteProcess(event, Map.of(MQEnum.LOCAL_MESSAGE_ID_KEY, "evt-pay"));

        verify(goodsSalesEventDomain).onOrderGoodsSold(event, "evt-pay");
        verify(supplierEventDomain).onOrderPaySuccess(event, "evt-pay");
        verify(spuTagMetricEventDomain).onOrderPaid(event);
    }

    private StoreGoodsSalesDO storeRow(LocalDateTime occurredAt, String eventId) {
        StoreGoodsSalesDO row = new StoreGoodsSalesDO();
        row.setStoreId(9L);
        row.setChannelId(3L);
        row.setSkuOrderId(11L);
        row.setSpuId(101L);
        row.setSkuId(1001L);
        row.setSalesCount(2);
        row.setPayAmount(Money.of(1200L));
        row.setMemberOrder(true);
        row.setEventId(eventId);
        row.setEventTime(occurredAt);
        return row;
    }
}
