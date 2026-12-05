package com.newzkl.platform.plugin.appmarket.infrastructure.adapt.api;

import com.newzkl.platform.base.biz.finance.facade.PurseFacade;
import com.newzkl.platform.base.biz.finance.facade.model.PurseAlterRpcReq;
import com.newzkl.platform.base.common.core.model.money.Money;
import com.newzkl.platform.base.common.ddd.model.enums.account.AccountEnum;
import com.newzkl.platform.base.common.ddd.model.enums.finance.PurseEnum;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.mockito.junit.jupiter.MockitoSettings;
import org.mockito.quality.Strictness;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.Mockito.verify;

/**
 * 钱包入账端口实现测试
 *
 * @author noah
 */
@ExtendWith(MockitoExtension.class)
@MockitoSettings(strictness = Strictness.LENIENT)
@DisplayName("钱包入账端口实现")
class AppMarketPurseApiImplTest {

    @Mock
    private PurseFacade purseFacade;

    @InjectMocks
    private AppMarketPurseApiImpl appMarketPurseApi;

    @Test
    @DisplayName("入账统一按会员身份并携带计划记录号")
    void purseAdd_memberIdentity() {
        appMarketPurseApi.purseAdd("AMR7001-300-2-0-2-1", 1001L, PurseEnum.Type.CCI_COIN,
                PurseEnum.AlterType.APPMARKET_REWARD, Money.of("560.00"));

        ArgumentCaptor<PurseAlterRpcReq> captor = ArgumentCaptor.forClass(PurseAlterRpcReq.class);
        verify(purseFacade).purseAdd(captor.capture());
        PurseAlterRpcReq req = captor.getValue();
        assertEquals(AccountEnum.Identity.MEMBER, req.getIdentity());
        assertEquals(1001L, req.getAccountId());
        assertEquals(PurseEnum.Type.CCI_COIN, req.getPurseType());
        assertEquals(PurseEnum.AlterType.APPMARKET_REWARD, req.getAlterType());
        assertEquals("AMR7001-300-2-0-2-1", req.getBizNo());
        assertEquals(Money.of("560.00"), req.getAmount());
    }
}
