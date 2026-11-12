package com.newzkl.platform.plugin.blockchain.action.aspect;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.newzkl.platform.base.common.core.model.res.PlatformResult;
import com.newzkl.platform.base.common.ddd.model.annotation.ChainBizNoField;
import com.newzkl.platform.base.common.ddd.action.evidence.ChainEvidenceView;
import com.newzkl.platform.base.common.ddd.model.enums.blockchain.BlockchainEnum.BizType;
import com.newzkl.platform.base.common.ddd.model.enums.finance.PurseEnum;
import com.newzkl.platform.plugin.blockchain.domain.EvidenceDomain;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.aop.aspectj.annotation.AspectJProxyFactory;
import org.springframework.web.bind.annotation.RestController;

import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertInstanceOf;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

/**
 * {@code ChainEvidenceAspect} 切点行为测试
 *
 * <p>经 {@link AspectJProxyFactory} 起真实 AOP 代理, 验证仅 {@code @ChainEvidenceView} 标记的
 * controller 方法进入切面, 未标记方法零拦截零开销</p>
 *
 * @author noah
 */
@ExtendWith(MockitoExtension.class)
@DisplayName("存证出参增强切点: 仅 @ChainEvidenceView 标记方法拦截")
class ChainEvidenceAspectPointcutTest {

    @Mock
    private EvidenceDomain evidenceDomain;

    private ObjectMapper objectMapper;

    /**
     * 桩出参: 字段级注解取号
     */
    public static class MarkedRes {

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
     * 桩 controller: 同类内标记/未标记两方法, 出参模型相同
     */
    @RestController
    public static class DummyController {

        public PlatformResult<MarkedRes> unmarked() {
            return PlatformResult.success(res());
        }

        @ChainEvidenceView
        public PlatformResult<MarkedRes> marked() {
            return PlatformResult.success(res());
        }

        private static MarkedRes res() {
            MarkedRes body = new MarkedRes();
            body.setOutSpuId(7L);
            return body;
        }
    }

    private static com.newzkl.platform.plugin.blockchain.model.dto.BlockEvidenceDTO record() {
        com.newzkl.platform.plugin.blockchain.model.dto.BlockEvidenceDTO dto =
                new com.newzkl.platform.plugin.blockchain.model.dto.BlockEvidenceDTO();
        dto.setId(1L);
        dto.setBizNo("7");
        dto.setEvidenceNo("CKC-7");
        return dto;
    }

    private DummyController proxy;

    @BeforeEach
    void setUp() {
        objectMapper = new ObjectMapper();
        AspectJProxyFactory factory = new AspectJProxyFactory(new DummyController());
        factory.addAspect(new ChainEvidenceAspect(evidenceDomain, objectMapper));
        proxy = factory.getProxy();
    }

    @Test
    @DisplayName("切点: 未标记方法零领域交互, 出参对象原样")
    void pointcut_unmarked_zeroInteraction() {
        PlatformResult<MarkedRes> out = proxy.unmarked();

        assertInstanceOf(MarkedRes.class, out.getData());
        verify(evidenceDomain, never()).viewByBizNos(eq(BizType.GOODS_AUDIT), eq(java.util.List.of("7")), eq(1));
    }

    @Test
    @DisplayName("切点: 标记方法进入切面, 出参 data 替换为注入后的 JSON 树")
    void pointcut_marked_intercepts() {
        when(evidenceDomain.viewByBizNos(eq(BizType.GOODS_AUDIT), eq(java.util.List.of("7")), eq(1)))
                .thenReturn(Map.of("7", record()));

        PlatformResult<MarkedRes> out = proxy.marked();

        assertInstanceOf(JsonNode.class, out.getData());
        verify(evidenceDomain, times(1)).viewByBizNos(eq(BizType.GOODS_AUDIT), eq(java.util.List.of("7")), eq(1));
        assertSame(DummyController.class, proxy.getClass().getSuperclass());
    }
}
