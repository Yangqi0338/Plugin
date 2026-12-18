package com.newzkl.platform.plugin.platform.infrastructure.adapt.api;

import com.newzkl.platform.base.biz.finance.facade.AccountConfigFacade;
import com.newzkl.platform.base.biz.market.facade.MarketRelationFacade;
import com.newzkl.platform.base.common.ddd.facade.ChargeConfigChannelReq;
import com.newzkl.platform.base.common.ddd.model.enums.account.ChannelEnum;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.springframework.test.util.ReflectionTestUtils;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

class TenantMarketScopeTest {
    @Test
    void initialScopeIsExclusiveAndDoesNotReplaceFees() {
        var api = new TenantMarketApiImpl();
        var markets = mock(MarketRelationFacade.class);
        var configs = mock(AccountConfigFacade.class);
        ReflectionTestUtils.setField(api, "marketRelationFacade", markets);
        ReflectionTestUtils.setField(api, "accountConfigFacade", configs);
        when(markets.createExclusiveMarket(any())).thenReturn(81L);
        assertEquals(81L, api.createExclusiveMarket(11L, "A", "A", 91L));
        var saved = ArgumentCaptor.forClass(ChargeConfigChannelReq.class);
        verify(configs).saveChannelChargeConfig(saved.capture());
        assertEquals(91L, saved.getValue().getChannelId());
        assertEquals(ChannelEnum.PalletScope.BIND_EXCLUSIVE_MARKET, saved.getValue().getPalletScope());
        assertNull(saved.getValue().getPlatformConfig());
    }
}
