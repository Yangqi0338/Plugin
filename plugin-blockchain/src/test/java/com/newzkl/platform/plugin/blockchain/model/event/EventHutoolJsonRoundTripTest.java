package com.newzkl.platform.plugin.blockchain.model.event;

import cn.hutool.json.JSONUtil;
import com.newzkl.platform.base.common.ddd.model.enums.blockchain.BlockchainEnum.BizType;
import com.newzkl.platform.base.common.ddd.model.enums.blockchain.BlockchainEnum.VerifyChannel;
import com.newzkl.platform.base.common.ddd.model.enums.blockchain.BlockchainEnum.VerifyResult;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.time.LocalDateTime;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * MQ 事件枚举字段 hutool JSON 往返验证
 *
 * <p>MQUtil 收发均为 hutool JSONUtil (非 Jackson), 枚举字段上线前必须实证:
 * 线上格式仍为 code 数值 (与 Integer 字符串时期契约兼容), 且 toBean 能还原枚举</p>
 */
@DisplayName("MQ 事件枚举字段 hutool JSON 往返")
class EventHutoolJsonRoundTripTest {

    @Test
    @DisplayName("上链事件序列化输出 code 数值而非枚举名")
    void shouldSerializeOnChainEnumAsCode() {
        BlockchainOnChainEvent event = new BlockchainOnChainEvent(
                7L, 1, 1001L, BizType.ORDER_PAY, LocalDateTime.of(2026, 10, 30, 10, 0),
                "DD12340871", "商品A", 882315L, 50001L);
        String json = JSONUtil.toJsonStr(event);
        assertTrue(json.contains("\"bizType\":2"), "bizType 应序列化为 code=2: " + json);
    }

    @Test
    @DisplayName("上链事件数字 code 反序列化还原枚举")
    void shouldDeserializeOnChainCodeToEnum() {
        String json = "{\"accountId\":7,\"accountType\":1,\"evidenceId\":1001,\"bizType\":2,\"occurredAt\":null}";
        BlockchainOnChainEvent event = JSONUtil.toBean(json, BlockchainOnChainEvent.class, false);
        assertEquals(BizType.ORDER_PAY, event.getBizType());
    }

    @Test
    @DisplayName("核验事件序列化输出 code 数值而非枚举名")
    void shouldSerializeVerifyEnumAsCode() {
        BlockchainVerifyEvent event = new BlockchainVerifyEvent(
                7L, 1001L, VerifyChannel.PLATFORM, VerifyResult.PASS,
                LocalDateTime.of(2026, 10, 30, 10, 0),
                "DD12340871", "EV2026103010000001", BizType.ORDER_PAY, 66L, 2);
        String json = JSONUtil.toJsonStr(event);
        assertTrue(json.contains("\"channel\":4"), "channel 应序列化为 code=4: " + json);
        assertTrue(json.contains("\"result\":1"), "result 应序列化为 code=1: " + json);
    }

    @Test
    @DisplayName("核验事件数字 code 反序列化还原枚举")
    void shouldDeserializeVerifyCodeToEnum() {
        String json = "{\"supplierId\":7,\"evidenceId\":1001,\"channel\":2,\"result\":2,\"occurredAt\":null}";
        BlockchainVerifyEvent event = JSONUtil.toBean(json, BlockchainVerifyEvent.class, false);
        assertEquals(VerifyChannel.SUPPLIER, event.getChannel());
        assertEquals(VerifyResult.FAIL, event.getResult());
    }
}
