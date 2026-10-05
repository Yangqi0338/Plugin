package com.newzkl.platform.plugin.blockchain.domain.impl;

import cn.hutool.json.JSONObject;
import com.newzkl.platform.plugin.blockchain.domain.adapt.handler.EvidenceNodeHandler;
import com.newzkl.platform.plugin.blockchain.model.dto.BlockEvidenceDTO;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * {@code EvidenceNodeDispatcher} 行为测试
 *
 * <p>用手工 Stub handler, 不引 Mockito: 验证事件键路由 + 统一 JSON 解析 + 结果透传</p>
 *
 * @author noah
 */
@DisplayName("节点分发器: 事件键路由 + 统一解析 + 重复事件键启动即抛错")
class EvidenceNodeDispatcherTest {

    /**
     * 可编程 Stub handler, 记录收到的入参
     */
    private static class StubHandler implements EvidenceNodeHandler {

        private String event = "goods:spu:audit:pass";

        private Optional<BlockEvidenceDTO> result = Optional.empty();

        private String lastMessage;

        private JSONObject lastPayload;

        @Override
        public String event() {
            return event;
        }

        @Override
        public Optional<BlockEvidenceDTO> build(String message, JSONObject payload) {
            lastMessage = message;
            lastPayload = payload;
            return result;
        }
    }

    @Test
    @DisplayName("route: 按事件键命中 handler")
    void route_hit_returnsHandler() {
        StubHandler handler = new StubHandler();

        EvidenceNodeDispatcher dispatcher = new EvidenceNodeDispatcher(List.of(handler));

        assertTrue(dispatcher.route("goods:spu:audit:pass").isPresent());
        assertTrue(dispatcher.route("other:tag").isEmpty());
    }

    @Test
    @DisplayName("build: 未知事件键直接 empty, 不解析不调 handler")
    void build_unknownTag_returnsEmpty() {
        EvidenceNodeDispatcher dispatcher = new EvidenceNodeDispatcher(List.of());

        Optional<BlockEvidenceDTO> record = dispatcher.build("order:create", "{\"a\":1}");

        assertTrue(record.isEmpty());
    }

    @Test
    @DisplayName("build: handler 收到原文 + 解析后 payload, 结果透传")
    void build_hit_passesRawMessageAndParsedPayload() {
        StubHandler handler = new StubHandler();
        BlockEvidenceDTO expected = new BlockEvidenceDTO();
        handler.result = Optional.of(expected);
        EvidenceNodeDispatcher dispatcher = new EvidenceNodeDispatcher(List.of(handler));

        Optional<BlockEvidenceDTO> record = dispatcher.build(
                "goods:spu:audit:pass", "{\"spuId\":9527}");

        assertTrue(record.isPresent());
        assertEquals(expected, record.get());
        assertEquals("{\"spuId\":9527}", handler.lastMessage);
        assertEquals(9527, handler.lastPayload.getInt("spuId"));
    }

    @Test
    @DisplayName("build: 非 JSON 负载不路由 handler, 返回 empty 不抛异常")
    void build_nonJsonMessage_returnsEmpty() {
        StubHandler handler = new StubHandler();
        EvidenceNodeDispatcher dispatcher = new EvidenceNodeDispatcher(List.of(handler));

        Optional<BlockEvidenceDTO> record = dispatcher.build("goods:spu:audit:pass", "plain-text");

        assertTrue(record.isEmpty());
        assertNull(handler.lastMessage);
    }

    @Test
    @DisplayName("build: handler 返回 empty(身份过滤等) 原样透传")
    void build_handlerEmpty_returnsEmpty() {
        StubHandler handler = new StubHandler();
        EvidenceNodeDispatcher dispatcher = new EvidenceNodeDispatcher(List.of(handler));

        assertFalse(dispatcher.build("goods:spu:audit:pass", "{\"spuId\":1}").isPresent());
    }

    @Test
    @DisplayName("构造: 两个 handler 声明同一事件键, 启动即抛错(fail-fast)")
    void constructor_duplicateTag_throws() {
        StubHandler h1 = new StubHandler();
        StubHandler h2 = new StubHandler();

        assertThrows(IllegalStateException.class, () -> new EvidenceNodeDispatcher(List.of(h1, h2)));
    }
}
