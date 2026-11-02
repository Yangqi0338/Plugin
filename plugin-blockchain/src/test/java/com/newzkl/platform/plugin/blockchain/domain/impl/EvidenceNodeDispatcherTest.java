package com.newzkl.platform.plugin.blockchain.domain.impl;

import cn.hutool.json.JSONObject;
import cn.hutool.json.JSONUtil;
import com.newzkl.platform.base.common.ddd.model.enums.finance.PurseEnum;
import com.newzkl.platform.plugin.blockchain.domain.adapt.api.BlockchainConfigApi;
import com.newzkl.platform.plugin.blockchain.domain.adapt.handler.EvidenceNodeHandler;
import com.newzkl.platform.plugin.blockchain.domain.adapt.repository.ConfigSupplierRepository;
import com.newzkl.platform.plugin.blockchain.facade.model.BlockchainConfigVO;
import com.newzkl.platform.plugin.blockchain.model.dto.BlockEvidenceDTO;
import com.newzkl.platform.plugin.blockchain.model.dto.ConfigSupplierDTO;
import com.newzkl.platform.base.common.ddd.model.enums.blockchain.BlockchainEnum.BizType;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * {@code EvidenceNodeDispatcher} 行为测试
 *
 * <p>用手工 Stub handler, 不引 Mockito: 验证事件键路由 + 统一 JSON 解析 + 结果透传 + 写入前整单同判上链判定</p>
 *
 * @author noah
 */
@DisplayName("节点分发器: 事件键路由 + 统一解析 + 重复事件键启动即抛错 + 写入前整单同判上链判定")
class EvidenceNodeDispatcherTest {

    /**
     * 可编程 Stub handler, 记录收到的入参
     */
    private static class StubHandler implements EvidenceNodeHandler {

        private String event = "goods:spu:audit:pass";

        private List<BlockEvidenceDTO> result = List.of();

        private JSONObject lastPayload;

        @Override
        public String event() {
            return event;
        }

        @Override
        public List<BlockEvidenceDTO> build(JSONObject payload) {
            lastPayload = payload;
            return result;
        }

        @Override
        public void onChainSuccess(BlockEvidenceDTO record) {
            // 后置路径不触达
        }
    }

    /**
     * 平台配置桩容器 (用例内可改开关)
     */
    private final BlockchainConfigVO stubConfig = new BlockchainConfigVO();

    /**
     * 供应商配置查询调用计数 (验证未携带供应商身份时零交互)
     */
    private int supplierQueryCalls;

    @Test
    @DisplayName("route: 按事件键命中 handler")
    void route_hit_returnsHandler() {
        StubHandler handler = new StubHandler();

        assertTrue(dispatcher(List.of(handler)).route("goods:spu:audit:pass").isPresent());
        assertTrue(dispatcher(List.of(handler)).route("other:tag").isEmpty());
    }

    @Test
    @DisplayName("build: 未知事件键直接空列表, 不解析不调 handler")
    void build_unknownTag_returnsEmpty() {
        List<BlockEvidenceDTO> records = dispatcher(List.of()).build("order:create", "{\"a\":1}");

        assertTrue(records.isEmpty());
    }

    @Test
    @DisplayName("build: handler 收到原文 + 解析后 payload, 结果透传")
    void build_hit_passesRawMessageAndParsedPayload() {
        StubHandler handler = new StubHandler();
        BlockEvidenceDTO expected = new BlockEvidenceDTO();
        handler.result = List.of(expected);

        List<BlockEvidenceDTO> records = dispatcher(List.of(handler)).build(
                "goods:spu:audit:pass", "{\"spuId\":9527}");

        assertEquals(1, records.size());
        assertEquals(expected, records.get(0));
        assertEquals(9527, handler.lastPayload.getInt("spuId"));
    }

    @Test
    @DisplayName("build: 非 JSON 负载不路由 handler, 返回空列表不抛异常")
    void build_nonJsonMessage_returnsEmpty() {
        StubHandler handler = new StubHandler();

        List<BlockEvidenceDTO> records = dispatcher(List.of(handler)).build("goods:spu:audit:pass", "plain-text");

        assertTrue(records.isEmpty());
    }

    @Test
    @DisplayName("build: handler 返回空列表(单据未命中等) 原样透传")
    void build_handlerEmpty_returnsEmpty() {
        StubHandler handler = new StubHandler();

        assertTrue(dispatcher(List.of(handler)).build("goods:spu:audit:pass", "{\"spuId\":1}").isEmpty());
    }

    @Test
    @DisplayName("build: 受控场景平台关, 整单不落存证记录")
    void build_controlledScenePlatformOff_returnsEmpty() {
        stubConfig.setSpuAudit(false);
        StubHandler handler = new StubHandler();
        handler.result = List.of(recordOf(BizType.GOODS_AUDIT));

        List<BlockEvidenceDTO> records = dispatcher(List.of(handler)).build(
                "goods:spu:audit:pass", "{\"spuId\":1}");

        assertTrue(records.isEmpty());
    }

    @Test
    @DisplayName("build: 平台开但供应商未配置(默认关), 整单不落存证记录")
    void build_platformOnSupplierUnconfigured_returnsEmpty() {
        stubConfig.setSpuAudit(true);
        StubHandler handler = new StubHandler();
        handler.result = List.of(supplierRecordOf(9527L));

        List<BlockEvidenceDTO> records = dispatcher(List.of(handler)).build(
                "goods:spu:audit:pass", "{\"spuId\":1}");

        assertTrue(records.isEmpty());
    }

    @Test
    @DisplayName("build: 平台开且供应商行开关开, 整单放行落全部角色记录")
    void build_platformOnSupplierOn_passes() {
        stubConfig.setSpuAudit(true);
        StubHandler handler = new StubHandler();
        handler.result = List.of(supplierRecordOf(9527L), channelRecordOf(88L));

        List<BlockEvidenceDTO> records = dispatcher(List.of(handler), "{\"spuAudit\":true}").build(
                "goods:spu:audit:pass", "{\"spuId\":1}");

        assertEquals(2, records.size());
    }

    @Test
    @DisplayName("build: 无供应商归属记录时按仅平台开关判定放行, 不查供应商配置")
    void build_noSupplierRole_platformSwitchOnly() {
        stubConfig.setSpuAudit(true);
        StubHandler handler = new StubHandler();
        handler.result = List.of(channelRecordOf(88L));

        List<BlockEvidenceDTO> records = dispatcher(List.of(handler)).build(
                "goods:spu:audit:pass", "{\"spuId\":1}");

        assertEquals(1, records.size());
        assertEquals(0, supplierQueryCalls);
    }

    @Test
    @DisplayName("build: 整单同判 — 供应商开关关, 同单渠道商记录一并拦截")
    void build_supplierOff_blocksWholeOrder() {
        stubConfig.setSpuAudit(true);
        StubHandler handler = new StubHandler();
        handler.result = new ArrayList<>(List.of(supplierRecordOf(9527L), channelRecordOf(88L)));

        List<BlockEvidenceDTO> records = dispatcher(List.of(handler), "{\"spuAudit\":false}").build(
                "goods:spu:audit:pass", "{\"spuId\":1}");

        assertTrue(records.isEmpty());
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
            public BlockchainConfigVO querySupplierConfig(Long supplierId) {
                supplierQueryCalls++;
                BlockchainConfigVO configVO = new BlockchainConfigVO();
                configVO.setSpuAudit(false);
                configVO.setOrderPay(false);
                configVO.setLogisticsDelivery(false);
                if (supplierConfigRow == null) {
                    return configVO;
                }
                BlockchainConfigVO parsed = JSONUtil.toBean(supplierConfigRow, BlockchainConfigVO.class);
                if (parsed != null) {
                    configVO.setSpuAudit(Boolean.TRUE.equals(parsed.getSpuAudit()));
                    configVO.setOrderPay(Boolean.TRUE.equals(parsed.getOrderPay()));
                    configVO.setLogisticsDelivery(Boolean.TRUE.equals(parsed.getLogisticsDelivery()));
                }
                return configVO;
            }

            @Override
            public ConfigSupplierDTO find(Long supplierId) {
                // 判定路径不触达
                return null;
            }

            @Override
            public void insert(ConfigSupplierDTO dto) {
                // 判定路径不触达
            }

            @Override
            public void update(ConfigSupplierDTO dto) {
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
    private BlockEvidenceDTO recordOf(BizType bizType) {
        BlockEvidenceDTO record = new BlockEvidenceDTO();
        record.setBizType(bizType);
        return record;
    }

    /**
     * 组装供应商归属记录 (链上判定按该记录定位供应商配置)
     *
     * @param supplierId 供应商账户主键
     * @return 供应商归属记录
     */
    private BlockEvidenceDTO supplierRecordOf(Long supplierId) {
        BlockEvidenceDTO record = recordOf(BizType.GOODS_AUDIT);
        record.setAccountType(PurseEnum.User.SUPPLIER.getCode());
        record.setAccountId(supplierId);
        return record;
    }

    /**
     * 组装渠道商归属记录 (同单跟随供应商判定)
     *
     * @param channelId 渠道商账户主键
     * @return 渠道商归属记录
     */
    private BlockEvidenceDTO channelRecordOf(Long channelId) {
        BlockEvidenceDTO record = recordOf(BizType.GOODS_AUDIT);
        record.setAccountType(PurseEnum.User.CHANNEL.getCode());
        record.setAccountId(channelId);
        return record;
    }
}
