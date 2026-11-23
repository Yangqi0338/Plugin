package com.newzkl.platform.plugin.bi.action.mq;

import com.newzkl.platform.base.common.core.mq.model.event.StoreGoodsMarketActivityEvent;
import com.newzkl.platform.plugin.bi.domain.service.impl.SupplierMarketOverviewDomain;
import org.junit.jupiter.api.Test;

import java.time.LocalDateTime;
import java.util.Map;

import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;

class MarketStoreGoodsListingBiConsumerTest {

    @Test
    void recordsBusinessTimeInsteadOfConsumptionTime() {
        var domain = mock(SupplierMarketOverviewDomain.class);
        var consumer = new MarketStoreGoodsListingBiConsumer(domain);
        var listedAt = LocalDateTime.of(2026, 11, 23, 10, 30);
        var event = new StoreGoodsMarketActivityEvent();
        event.setStoreGoodsId(42L);
        event.setMarketId(8L);
        event.setOccurredAt(listedAt);

        consumer.remoteProcess(event, Map.of());

        verify(domain).recordListing(42L, listedAt);
    }
}
