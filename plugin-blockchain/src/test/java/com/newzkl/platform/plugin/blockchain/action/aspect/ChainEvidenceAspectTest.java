package com.newzkl.platform.plugin.blockchain.action.aspect;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.newzkl.platform.base.common.core.model.res.PlatformResult;
import com.newzkl.platform.base.common.ddd.model.annotation.ChainBizNoField;
import com.newzkl.platform.base.common.ddd.model.enums.blockchain.BlockchainEnum.BizType;
import com.newzkl.platform.base.common.ddd.model.enums.blockchain.BlockchainEnum.State;
import com.newzkl.platform.base.common.ddd.model.enums.finance.PurseEnum;
import com.newzkl.platform.base.common.ddd.model.res.BaseRes;
import com.newzkl.platform.plugin.blockchain.domain.EvidenceDomain;
import com.newzkl.platform.plugin.blockchain.model.dto.BlockEvidenceDTO;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyCollection;
import static org.mockito.ArgumentMatchers.anyInt;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

/**
 * {@code ChainEvidenceAspect} 行为测试
 *
 * <p>纯 JUnit 5 + Mockito, mock 领域端口, 用桩出参验证字段级注解取号/getter 取号/JSON 同级注入/
 * 元数据缓存/按业务类型与账户类型分组批查/异常吞噬, 不启 Spring 上下文</p>
 *
 * @author noah
 */
@ExtendWith(MockitoExtension.class)
@DisplayName("存证出参增强切面 v3: 注解取号 + JSON 同级注入 + 分组批查 + 异常吞噬")
class ChainEvidenceAspectTest {

    @Mock
    private EvidenceDomain evidenceDomain;

    private ObjectMapper objectMapper;

    private ChainEvidenceAspect aspect;

    @BeforeEach
    void setUp() {
        // 对齐 Spring Boot 共享 ObjectMapper 行为: 注册 jsr310 + 关闭时间戳写法, LocalDateTime 序列化为 ISO 文本
        objectMapper = new ObjectMapper().findAndRegisterModules()
                .disable(com.fasterxml.jackson.databind.SerializationFeature.WRITE_DATES_AS_TIMESTAMPS);
        aspect = new ChainEvidenceAspect(evidenceDomain, objectMapper);
    }

    /**
     * 桩出参: 字段级注解取号 (bizNo 来源为自有字段)
     */
    private static class FieldRes extends BaseRes {

        @ChainBizNoField(bizType = BizType.GOODS_AUDIT, accountType = PurseEnum.User.SUPPLIER)
        private Long outSpuId;

        public Long getOutSpuId() {
            return outSpuId;
        }

        public void setOutSpuId(Long outSpuId) {
            this.outSpuId = outSpuId;
        }
    }

    /**
     * 桩出参: getter 级注解取号 (模拟 SpuVO.id 继承自 BaseRes 无法贴字段注解的场景)
     */
    private static class GetterRes extends BaseRes {

        @ChainBizNoField(bizType = BizType.GOODS_AUDIT, accountType = PurseEnum.User.SUPPLIER)
        @Override
        public Long getId() {
            return super.getId();
        }
    }

    /**
     * 桩出参: 另一业务类型与账户口径 (验证分组批查)
     */
    private static class OrderRes extends BaseRes {

        @ChainBizNoField(bizType = BizType.ORDER_PAY, accountType = PurseEnum.User.CHANNEL)
        private String orderNo;

        public String getOrderNo() {
            return orderNo;
        }

        public void setOrderNo(String orderNo) {
            this.orderNo = orderNo;
        }
    }

    /**
     * 桩出参: 无任何注解 (负缓存路径)
     */
    private static class PlainRes extends BaseRes {
    }

    /**
     * 桩出参: 无标注聚合, 内嵌集合字段一层展开 (模拟活动聚合出参)
     */
    private static class AggRes extends BaseRes {

        private List<FieldRes> goods;
        private List<PlainRes> awards;

        public List<FieldRes> getGoods() {
            return goods;
        }

        public void setGoods(List<FieldRes> goods) {
            this.goods = goods;
        }

        public List<PlainRes> getAwards() {
            return awards;
        }

        public void setAwards(List<PlainRes> awards) {
            this.awards = awards;
        }
    }

    /**
     * 桩出参: 自身已标注且带内嵌集合 (顶层条目优先, 内嵌不展开)
     */
    private static class AggAnnotatedRes extends BaseRes {

        @ChainBizNoField(bizType = BizType.GOODS_AUDIT, accountType = PurseEnum.User.SUPPLIER)
        private Long outSpuId;

        private List<FieldRes> goods;

        public Long getOutSpuId() {
            return outSpuId;
        }

        public void setOutSpuId(Long outSpuId) {
            this.outSpuId = outSpuId;
        }

        public List<FieldRes> getGoods() {
            return goods;
        }

        public void setGoods(List<FieldRes> goods) {
            this.goods = goods;
        }
    }

    private static BlockEvidenceDTO record(long id, String bizNo, String evidenceNo) {
        BlockEvidenceDTO record = new BlockEvidenceDTO();
        record.setId(id);
        record.setBizNo(bizNo);
        record.setBizType(BizType.GOODS_AUDIT);
        record.setEvidenceState(State.SUCCESS);
        record.setClientId("ckc");
        record.setChainTxHash("0x" + evidenceNo);
        record.setEvidenceNo(evidenceNo);
        record.setEvidenceTime(LocalDateTime.of(2026, 11, 11, 10, 15, 30));
        return record;
    }

    private static Page<Object> pageOf(Object... items) {
        Page<Object> page = new Page<>();
        page.setRecords(new ArrayList<>(List.of(items)));
        return page;
    }

    @Test
    @DisplayName("fill: 字段级注解取号, 存证信息以 chain 对象注入到标注字段同级, 未命中项不注入")
    void fill_fieldAnnotated_injectsSiblings() {
        FieldRes hit = new FieldRes();
        hit.setOutSpuId(7L);
        FieldRes miss = new FieldRes();
        miss.setOutSpuId(8L);
        when(evidenceDomain.viewByBizNos(eq(BizType.GOODS_AUDIT), eq(List.of("7", "8")), eq(1)))
                .thenReturn(Map.of("7", record(1L, "7", "CKC-7")));

        Object out = aspect.fill(PlatformResult.success(pageOf(hit, miss)));

        assertTrue(out instanceof PlatformResult<?>);
        JsonNode data = (JsonNode) ((PlatformResult<?>) out).getData();
        assertEquals(2, data.withArray("records").size());
        JsonNode hitNode = data.at("/records/0");
        assertEquals("0xCKC-7", hitNode.at("/chain/chainTxHash").asText());
        assertEquals("CKC-7", hitNode.at("/chain/evidenceNo").asText());
        assertEquals("商品审核通过", hitNode.at("/chain/bizTypeDesc").asText());
        assertFalse(data.at("/records/1").has("chain"));
    }

    @Test
    @DisplayName("fill: getter 级注解取号覆盖继承字段场景")
    void fill_getterAnnotated_injects() {
        GetterRes hit = new GetterRes();
        hit.setId(9L);
        when(evidenceDomain.viewByBizNos(eq(BizType.GOODS_AUDIT), eq(List.of("9")), eq(1)))
                .thenReturn(Map.of("9", record(2L, "9", "CKC-9")));

        Object out = aspect.fill(PlatformResult.success(pageOf(hit)));

        JsonNode data = (JsonNode) ((PlatformResult<?>) out).getData();
        assertEquals("CKC-9", data.at("/records/0/chain/evidenceNo").asText());
    }

    @Test
    @DisplayName("fill: 裸返回体 (非 PlatformResult 壳) 单对象直接替换为注入后的 JSON 树")
    void fill_singleBody_returnsInjectedNode() {
        FieldRes hit = new FieldRes();
        hit.setOutSpuId(10L);
        when(evidenceDomain.viewByBizNos(eq(BizType.GOODS_AUDIT), eq(List.of("10")), eq(1)))
                .thenReturn(Map.of("10", record(3L, "10", "CKC-10")));

        Object out = aspect.fill(hit);

        assertTrue(out instanceof JsonNode);
        assertEquals("ckc", ((JsonNode) out).at("/chain/clientId").asText());
        assertEquals("0xCKC-10", ((JsonNode) out).at("/chain/chainTxHash").asText());
        assertEquals("CKC-10", ((JsonNode) out).at("/chain/evidenceNo").asText());
        assertEquals(State.SUCCESS.getCode(), ((JsonNode) out).at("/chain/evidenceState").asInt());
    }

    @Test
    @DisplayName("fill: 混合出参类按 (bizType, accountType) 分组分别批查")
    void fill_mixedMeta_groupsQueries() {
        FieldRes spu = new FieldRes();
        spu.setOutSpuId(7L);
        OrderRes order = new OrderRes();
        order.setOrderNo("A1001");
        when(evidenceDomain.viewByBizNos(eq(BizType.GOODS_AUDIT), eq(List.of("7")), eq(1)))
                .thenReturn(Map.of("7", record(1L, "7", "CKC-7")));
        when(evidenceDomain.viewByBizNos(eq(BizType.ORDER_PAY), eq(List.of("A1001")), eq(2)))
                .thenReturn(Map.of("A1001", record(2L, "A1001", "CKC-A")));

        Object out = aspect.fill(PlatformResult.success(List.of(spu, order)));

        JsonNode data = (JsonNode) ((PlatformResult<?>) out).getData();
        assertEquals("CKC-7", data.get(0).at("/chain/evidenceNo").asText());
        assertEquals("CKC-A", data.get(1).at("/chain/evidenceNo").asText());
    }

    @Test
    @DisplayName("fill: 无注解出参/取号字段 null/空壳均零领域交互且响应体原样")
    void fill_noTargets_zeroInteraction() {
        PlainRes plain = new PlainRes();
        plain.setId(5L);
        FieldRes noBizNo = new FieldRes();
        Page<Object> emptyPage = pageOf();
        PlatformResult<?> plainBody = PlatformResult.success(plain);
        PlatformResult<?> nullBody = PlatformResult.success(null);

        assertSame(plainBody, aspect.fill(plainBody));
        assertSame(nullBody, aspect.fill(nullBody));
        assertSame(plain, aspect.fill(plain));
        aspect.fill(PlatformResult.success(List.of(noBizNo)));
        aspect.fill(PlatformResult.success(emptyPage));

        verify(evidenceDomain, never()).viewByBizNos(any(), anyCollection(), anyInt());
        assertFalse(plainBody.getData() instanceof JsonNode);
    }

    @Test
    @DisplayName("fill: 标注了但存证记录全未命中, 响应体不做 JSON 转换原样返回")
    void fill_annotatedNoHit_bodyUntouched() {
        FieldRes hit = new FieldRes();
        hit.setOutSpuId(7L);
        when(evidenceDomain.viewByBizNos(eq(BizType.GOODS_AUDIT), eq(List.of("7")), eq(1)))
                .thenReturn(Map.of());

        PlatformResult<?> body = PlatformResult.success(pageOf(hit));

        assertSame(body, aspect.fill(body));
        assertFalse(body.getData() instanceof JsonNode);
    }

    @Test
    @DisplayName("fill: 领域查询抛异常被吞噬, 响应体原样返回不击穿主业务")
    void fill_domainThrows_swallowed() {
        FieldRes hit = new FieldRes();
        hit.setOutSpuId(7L);
        when(evidenceDomain.viewByBizNos(any(), anyCollection(), anyInt()))
                .thenThrow(new RuntimeException("链库不可用"));

        PlatformResult<?> body = PlatformResult.success(pageOf(hit));

        assertSame(body, aspect.fill(body));
        assertFalse(body.getData() instanceof JsonNode);
    }

    @Test
    @DisplayName("fill: 展示扩展字段 (上链时间/区块高度/链名称) 随 chain 一并注入")
    void fill_displayFields_injected() {
        FieldRes hit = new FieldRes();
        hit.setOutSpuId(11L);
        BlockEvidenceDTO record = record(4L, "11", "CKC-11");
        record.setBlockHeight(8426508L);
        record.setChainName("中国知链CKC主网");
        when(evidenceDomain.viewByBizNos(eq(BizType.GOODS_AUDIT), eq(List.of("11")), eq(1)))
                .thenReturn(Map.of("11", record));

        Object out = aspect.fill(hit);

        JsonNode chain = ((JsonNode) out).at("/chain");
        assertEquals("2026-11-11T10:15:30", chain.at("/evidenceTime").asText());
        assertEquals(8426508L, chain.at("/blockHeight").asLong());
        assertEquals("中国知链CKC主网", chain.at("/chainName").asText());
    }

    @Test
    @DisplayName("fill: 展示扩展字段为 null 时注入空值不报错, chain 对象照常生成")
    void fill_displayFieldsNull_chainStillInjected() {
        FieldRes hit = new FieldRes();
        hit.setOutSpuId(12L);
        when(evidenceDomain.viewByBizNos(eq(BizType.GOODS_AUDIT), eq(List.of("12")), eq(1)))
                .thenReturn(Map.of("12", record(5L, "12", "CKC-12")));

        Object out = aspect.fill(hit);

        JsonNode chain = ((JsonNode) out).at("/chain");
        assertEquals("CKC-12", chain.at("/evidenceNo").asText());
        assertTrue(chain.at("/blockHeight").isNull());
        assertTrue(chain.at("/chainName").isNull());
    }

    @Test
    @DisplayName("fill: 同类多次调用走元数据缓存, 每次调用仍各查一次")
    void fill_repeatedCalls_cacheHitStillQueries() {
        FieldRes hit = new FieldRes();
        hit.setOutSpuId(7L);
        when(evidenceDomain.viewByBizNos(eq(BizType.GOODS_AUDIT), eq(List.of("7")), eq(1)))
                .thenReturn(Map.of("7", record(1L, "7", "CKC-7")));

        aspect.fill(PlatformResult.success(hit));
        aspect.fill(PlatformResult.success(hit));

        verify(evidenceDomain, times(2)).viewByBizNos(eq(BizType.GOODS_AUDIT), eq(List.of("7")), eq(1));
    }

    @Test
    @DisplayName("fill: 聚合出参内嵌集合一层展开, 命中商品行注入 chain, 聚合顶层与其他内嵌不注入")
    void fill_aggregateNested_injectsIntoInnerRows() {
        FieldRes hit = new FieldRes();
        hit.setOutSpuId(7L);
        FieldRes miss = new FieldRes();
        miss.setOutSpuId(8L);
        PlainRes award = new PlainRes();
        AggRes agg = new AggRes();
        agg.setGoods(List.of(hit, miss));
        agg.setAwards(List.of(award));
        when(evidenceDomain.viewByBizNos(eq(BizType.GOODS_AUDIT), eq(List.of("7", "8")), eq(1)))
                .thenReturn(Map.of("7", record(1L, "7", "CKC-7")));

        Object out = aspect.fill(PlatformResult.success(agg));

        JsonNode data = (JsonNode) ((PlatformResult<?>) out).getData();
        assertEquals("CKC-7", data.at("/goods/0/chain/evidenceNo").asText());
        assertEquals("0xCKC-7", data.at("/goods/0/chain/chainTxHash").asText());
        assertFalse(data.at("/goods/1").has("chain"));
        assertFalse(data.has("chain"));
        assertFalse(data.at("/awards/0").has("chain"));
    }

    @Test
    @DisplayName("fill: 自身已标注的聚合出参顶层优先, 内嵌集合不展开不批查")
    void fill_annotatedAggregate_nestedNotExpanded() {
        AggAnnotatedRes agg = new AggAnnotatedRes();
        agg.setOutSpuId(7L);
        FieldRes inner = new FieldRes();
        inner.setOutSpuId(8L);
        agg.setGoods(List.of(inner));
        when(evidenceDomain.viewByBizNos(eq(BizType.GOODS_AUDIT), eq(List.of("7")), eq(1)))
                .thenReturn(Map.of("7", record(1L, "7", "CKC-7")));

        Object out = aspect.fill(PlatformResult.success(agg));

        JsonNode data = (JsonNode) ((PlatformResult<?>) out).getData();
        assertEquals("CKC-7", data.at("/chain/evidenceNo").asText());
        assertFalse(data.at("/goods/0").has("chain"));
        verify(evidenceDomain, times(1)).viewByBizNos(any(), anyCollection(), anyInt());
    }
}
