package com.newzkl.platform.plugin.blockchain.domain.impl;

import cn.hutool.json.JSONObject;
import com.newzkl.platform.plugin.blockchain.domain.adapt.api.BlockchainConfigApi;
import com.newzkl.platform.plugin.blockchain.domain.adapt.handler.EvidenceNodeHandler;
import com.newzkl.platform.plugin.blockchain.domain.adapt.repository.ConfigSupplierRepository;
import com.newzkl.platform.plugin.blockchain.facade.model.BlockchainConfigVO;
import com.newzkl.platform.plugin.blockchain.infrastructure.entity.ConfigSupplierDO;
import com.newzkl.platform.plugin.blockchain.model.dto.BlockEvidenceDTO;
import com.newzkl.platform.plugin.blockchain.model.enums.EvidenceBizType;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * {@code EvidenceNodeDispatcher} 行为测试
 *
 * <p>用手工 Stub handler, 不引 Mockito: 验证事件键路由 + 统一 JSON 解析 + 结果透传 + 写入前上链判定</p>
 *
 * @author noah
 */
@DisplayName("节点分发器: 事件键路由 + 统一解析 + 重复事件键启动即抛错 + 写入前上链判定")
class EvidenceNodeDispatcherTest {

    /**
     * 可编程 Stub handler, 记录收到的入参
     */
    private static class StubHandler implements EvidenceNodeHandler {

        private String event = "goods:spu:audit:pass";

        private Optional<BlockEvidenceDTO> result = Optional.empty();

        private JSONObject lastPayload;

        @Override
        public String event() {
            return event;
        }

        @Override
        public Optional<BlockEvidenceDTO> build(JSONObject payload) {
            lastPayload = payload;
            return result;
        }
    }

    /**
     * 平台配置桩容器 (用例内可改开关)
     */
    private final BlockchainConfigVO stubConfig = new BlockchainConfigVO();

    @Test
    @DisplayName("route: 按事件键命中 handler")
    void route_hit_returnsHandler() {
        StubHandler handler = new StubHandler();

        assertTrue(dispatcher(List.of(handler)).route("goods:spu:audit:pass").isPresent());
        assertTrue(dispatcher(List.of(handler)).route("other:tag").isEmpty());
    }

    @Test
    @DisplayName("build: 未知事件键直接 empty, 不解析不调 handler")
    void build_unknownTag_returnsEmpty() {
        Optional<BlockEvidenceDTO> record = dispatcher(List.of()).build("order:create", "{\"a\":1}");

        assertTrue(record.isEmpty());
    }

    @Test
    @DisplayName("build: handler 收到原文 + 解析后 payload, 结果透传")
    void build_hit_passesRawMessageAndParsedPayload() {
        StubHandler handler = new StubHandler();
        BlockEvidenceDTO expected = new BlockEvidenceDTO();
        handler.result = Optional.of(expected);

        Optional<BlockEvidenceDTO> record = dispatcher(List.of(handler)).build(
                "goods:spu:audit:pass", "{\"spuId\":9527}");

        assertTrue(record.isPresent());
        assertEquals(expected, record.get());
        assertEquals(9527, handler.lastPayload.getInt("spuId"));
    }

    @Test
    @DisplayName("build: 非 JSON 负载不路由 handler, 返回 empty 不抛异常")
    void build_nonJsonMessage_returnsEmpty() {
        StubHandler handler = new StubHandler();

        Optional<BlockEvidenceDTO> record = dispatcher(List.of(handler)).build("goods:spu:audit:pass", "plain-text");

        assertTrue(record.isEmpty());
    }

    @Test
    @DisplayName("build: handler 返回 empty(身份过滤等) 原样透传")
    void build_handlerEmpty_returnsEmpty() {
        StubHandler handler = new StubHandler();

        assertFalse(dispatcher(List.of(handler)).build("goods:spu:audit:pass", "{\"spuId\":1}").isPresent());
    }

    @Test
    @DisplayName("build: 受控场景平台关, 不落存证记录")
    void build_controlledScenePlatformOff_returnsEmpty() {
        stubConfig.setSpuAudit(false);
        StubHandler handler = new StubHandler();
        handler.result = Optional.of(recordOf(EvidenceBizType.GOODS_AUDIT));

        Optional<BlockEvidenceDTO> record = dispatcher(List.of(handler)).build(
                "goods:spu:audit:pass", "{\"spuId\":1}");

        assertTrue(record.isEmpty());
    }

    @Test
    @DisplayName("build: 平台开但供应商未配置(默认关), 不落存证记录")
    void build_platformOnSupplierUnconfigured_returnsEmpty() {
        stubConfig.setSpuAudit(true);
        StubHandler handler = new StubHandler();
        BlockEvidenceDTO record = recordOf(EvidenceBizType.GOODS_AUDIT);
        record.setAccountId(9527L);
        handler.result = Optional.of(record);

        Optional<BlockEvidenceDTO> actual = dispatcher(List.of(handler)).build(
                "goods:spu:audit:pass", "{\"spuId\":1}");

        assertTrue(actual.isEmpty());
    }

    @Test
    @DisplayName("build: 平台开且供应商行开关开, 放行落记录")
    void build_platformOnSupplierOn_passes() {
        stubConfig.setSpuAudit(true);
        StubHandler handler = new StubHandler();
        BlockEvidenceDTO record = recordOf(EvidenceBizType.GOODS_AUDIT);
        record.setAccountId(9527L);
        handler.result = Optional.of(record);

        Optional<BlockEvidenceDTO> actual = dispatcher(List.of(handler), "{\"spuAudit\":true}").build(
                "goods:spu:audit:pass", "{\"spuId\":1}");

        assertTrue(actual.isPresent());
    }

    @Test
    @DisplayName("build: 未收录场景(注册等)不受管控恒放行")
    void build_uncontrolledScene_passes() {
        StubHandler handler = new StubHandler();
        handler.result = Optional.of(recordOf(EvidenceBizType.SUPPLIER_REGISTER));

        Optional<BlockEvidenceDTO> actual = dispatcher(List.of(handler)).build(
                "goods:spu:audit:pass", "{\"spuId\":1}");

        assertTrue(actual.isPresent());
    }

    @Test
    @DisplayName("构造: 两个 handler 声明同一事件键, 启动即抛错(fail-fast)")
    void constructor_duplicateTag_throws() {
        StubHandler h1 = new StubHandler();
        StubHandler h2 = new StubHandler();

        assertThrows(IllegalStateException.class, () -> dispatcher(List.of(h1, h2)));
    }

    /**
     * 组装被测分发器 (平台配置桩 + 供应商配置查空桩)
     *
     * @param handlers 节点 handler 列表
     * @return 被测分发器
     */
    private EvidenceNodeDispatcher dispatcher(List<EvidenceNodeHandler> handlers) {
        return dispatcher(handlers, null);
    }

    /**
     * 组装被测分发器 (平台配置桩 + 指定供应商配置行)
     *
     * @param handlers          节点 handler 列表
     * @param supplierConfigRow 供应商配置 JSON (null 按未配置)
     * @return 被测分发器
     */
    private EvidenceNodeDispatcher dispatcher(List<EvidenceNodeHandler> handlers, String supplierConfigRow) {
        BlockchainConfigApi configApi = new BlockchainConfigApi() {
            @Override
            public BlockchainConfigVO queryConfig() {
                return stubConfig;
            }

            @Override
            public void saveConfig(BlockchainConfigVO configVO) {
                // 判定路径不触达
            }
        };
        ConfigSupplierRepository supplierRepository = new ConfigSupplierRepository() {
            @Override
            public ConfigSupplierDO queryBySupplierId(Long supplierId) {
                if (supplierConfigRow == null) {
                    return null;
                }
                ConfigSupplierDO configSupplierDO = new ConfigSupplierDO();
                configSupplierDO.setBlockchainConfig(supplierConfigRow);
                return configSupplierDO;
            }

            @Override
            public void save(ConfigSupplierDO configSupplierDO) {
                // 判定路径不触达
            }
        };
        return new EvidenceNodeDispatcher(handlers, configApi, supplierRepository);
    }

    /**
     * 组装最小待上链记录
     *
     * @param bizType 存证业务类型
     * @return 仅含 bizType 的记录
     */
    private BlockEvidenceDTO recordOf(EvidenceBizType bizType) {
        BlockEvidenceDTO record = new BlockEvidenceDTO();
        record.setBizType(bizType);
        return record;
    }
}
