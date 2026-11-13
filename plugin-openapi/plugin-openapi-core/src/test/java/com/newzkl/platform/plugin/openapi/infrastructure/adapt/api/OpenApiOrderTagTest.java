package com.newzkl.platform.plugin.openapi.infrastructure.adapt.api;

import com.newzkl.platform.base.biz.order.facade.OrderFacade;
import com.newzkl.platform.base.biz.order.facade.model.api.order.ApiOrderReq;
import com.newzkl.platform.base.common.ddd.model.enums.account.AccountEnum;
import com.newzkl.platform.plugin.openapi.domain.adapt.api.GoodsTagApi;
import org.junit.jupiter.api.Test;
import org.springframework.test.util.ReflectionTestUtils;
import static org.mockito.Mockito.*;

class OpenApiOrderTagTest {
    @Test
    void orderQueriesCarryTrustedIdentityWithoutChangingAccountScope() {
        OrderApiImpl api = new OrderApiImpl();
        OrderFacade facade = mock(OrderFacade.class);
        GoodsTagApi tags = mock(GoodsTagApi.class);
        ReflectionTestUtils.setField(api, "orderFacade", facade);
        ReflectionTestUtils.setField(api, "goodsTagApi", tags);
        when(tags.viewerIdentity(42L)).thenReturn(AccountEnum.Identity.MEMBER);
        api.list(42L, new ApiOrderReq());
        api.detail(42L, "external-order");
        verify(facade).apiList(argThat(query -> query.getChannelId().equals(42L)
                && Long.valueOf(1000L).equals(query.getViewerIdentityCode())));
        verify(facade).apiDetail(argThat(query -> query.getChannelId().equals(42L)
                && Long.valueOf(1000L).equals(query.getViewerIdentityCode())));
    }
}
