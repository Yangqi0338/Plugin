package com.newzkl.platform.plugin.blockchain.infrastructure.gateway.handler;

import cn.hutool.json.JSONUtil;
import com.newzkl.platform.base.biz.account.application.service.AccountService;
import com.newzkl.platform.base.biz.account.model.res.AccountAggRes;
import com.newzkl.platform.base.common.ddd.model.enums.account.AccountEnum;
import com.newzkl.platform.plugin.blockchain.model.dto.BlockEvidenceDTO;
import com.newzkl.platform.plugin.blockchain.model.enums.EvidenceBizType;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.anyList;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.when;

/**
 * {@code AccountRegisterNodeHandler} 行为测试
 *
 * <p>同一事件按账号身份细分: 供应商/渠道商上链, 会员与其它身份不上链</p>
 *
 * @author noah
 */
@ExtendWith(MockitoExtension.class)
@DisplayName("账户注册节点: 按账号身份细分 bizType, 会员不上链")
class AccountRegisterNodeHandlerTest {

    @Mock
    private AccountService accountService;

    @InjectMocks
    private AccountRegisterNodeHandler handler;

    /**
     * 构造指定身份的账号聚合
     */
    private AccountAggRes account(AccountEnum.Identity... identities) {
        AccountAggRes res = new AccountAggRes();
        res.setIdentityList(List.of(identities));
        res.setRealName("张三");
        return res;
    }

    @Test
    @DisplayName("事件声明为 account:registered")
    void event_isAccountRegistered() {
        assertEquals("account:registered", handler.event());
    }

    @Test
    @DisplayName("供应商身份 → SUPPLIER_REGISTER, bizNo=accountId, summary 含账号信息")
    void build_identitySupplier_mapsToSupplierRegister() {
        when(accountService.aggDetail(anyList(), eq(66L))).thenReturn(account(AccountEnum.Identity.SUPPLIER));
        String message = "{\"accountId\":66}";

        Optional<BlockEvidenceDTO> record = handler.build(JSONUtil.parseObj(message));

        assertTrue(record.isPresent());
        assertEquals(EvidenceBizType.SUPPLIER_REGISTER, record.get().getBizType());
        assertEquals("66", record.get().getBizNo());
        assertEquals("供应商注册：张三", record.get().getSummary());
    }

    @Test
    @DisplayName("渠道商身份 → CHANNEL_REGISTER")
    void build_identityChannel_mapsToChannelRegister() {
        when(accountService.aggDetail(anyList(), eq(66L))).thenReturn(account(AccountEnum.Identity.CHANNEL));

        Optional<BlockEvidenceDTO> record = handler.build(JSONUtil.parseObj("{\"accountId\":66}"));

        assertTrue(record.isPresent());
        assertEquals(EvidenceBizType.CHANNEL_REGISTER, record.get().getBizType());
    }

    @Test
    @DisplayName("仅会员身份: 不上链")
    void build_identityMember_returnsEmpty() {
        when(accountService.aggDetail(anyList(), eq(66L))).thenReturn(account(AccountEnum.Identity.MEMBER));

        assertTrue(handler.build(JSONUtil.parseObj("{\"accountId\":66}")).isEmpty());
    }

    @Test
    @DisplayName("账号身份查询为空: 不上链")
    void build_identityNull_returnsEmpty() {
        AccountAggRes res = new AccountAggRes();
        res.setIdentityList(null);
        when(accountService.aggDetail(anyList(), eq(66L))).thenReturn(res);

        assertTrue(handler.build(JSONUtil.parseObj("{\"accountId\":66}")).isEmpty());
    }

    @Test
    @DisplayName("负载缺 accountId: 不命中不产生脏记录")
    void build_missingBizNo_returnsEmpty() {
        assertTrue(handler.build(JSONUtil.parseObj("{}")).isEmpty());
    }
}
