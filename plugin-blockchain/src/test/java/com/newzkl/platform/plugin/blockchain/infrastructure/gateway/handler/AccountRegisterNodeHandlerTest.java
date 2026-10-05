package com.newzkl.platform.plugin.blockchain.infrastructure.gateway.handler;

import cn.hutool.json.JSONUtil;
import com.newzkl.platform.plugin.blockchain.model.dto.BlockEvidenceDTO;
import com.newzkl.platform.plugin.blockchain.model.enums.EvidenceBizType;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * {@code AccountRegisterNodeHandler} 行为测试
 *
 * <p>同一事件按 identity 细分: 1001 供应商 / 1002 渠道商上链, 1000 会员与未知身份不上链</p>
 *
 * @author noah
 */
@DisplayName("账户注册节点: identity 细分 bizType, 会员不上链")
class AccountRegisterNodeHandlerTest {

    private final AccountRegisterNodeHandler handler = new AccountRegisterNodeHandler();

    @Test
    @DisplayName("事件声明为 account:registered")
    void event_isAccountRegistered() {
        assertEquals("account:registered", handler.event());
    }

    @Test
    @DisplayName("identity=1001 供应商 → SUPPLIER_REGISTER, bizNo=accountId")
    void build_identitySupplier_mapsToSupplierRegister() {
        String message = "{\"accountId\":66,\"identity\":1001}";

        Optional<BlockEvidenceDTO> record = handler.build(message, JSONUtil.parseObj(message));

        assertTrue(record.isPresent());
        assertEquals(EvidenceBizType.SUPPLIER_REGISTER.getCode(), record.get().getBizType());
        assertEquals("66", record.get().getBizNo());
        assertEquals(message, record.get().getContent());
    }

    @Test
    @DisplayName("identity=1002 渠道商 → CHANNEL_REGISTER")
    void build_identityChannel_mapsToChannelRegister() {
        String message = "{\"accountId\":66,\"identity\":1002}";

        Optional<BlockEvidenceDTO> record = handler.build(message, JSONUtil.parseObj(message));

        assertTrue(record.isPresent());
        assertEquals(EvidenceBizType.CHANNEL_REGISTER.getCode(), record.get().getBizType());
    }

    @Test
    @DisplayName("identity=1000 会员: 不上链")
    void build_identityMember_returnsEmpty() {
        String message = "{\"accountId\":66,\"identity\":1000}";

        assertTrue(handler.build(message, JSONUtil.parseObj(message)).isEmpty());
    }

    @Test
    @DisplayName("负载缺 identity 字段: 不上链")
    void build_missingIdentity_returnsEmpty() {
        String message = "{\"accountId\":66}";

        assertTrue(handler.build(message, JSONUtil.parseObj(message)).isEmpty());
    }

    @Test
    @DisplayName("负载缺 accountId: 不命中不产生脏记录")
    void build_missingBizNo_returnsEmpty() {
        String message = "{\"identity\":1001}";

        assertTrue(handler.build(message, JSONUtil.parseObj(message)).isEmpty());
    }
}
