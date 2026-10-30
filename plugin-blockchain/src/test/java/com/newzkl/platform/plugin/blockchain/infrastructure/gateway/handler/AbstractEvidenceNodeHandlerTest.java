package com.newzkl.platform.plugin.blockchain.infrastructure.gateway.handler;

import cn.hutool.json.JSONObject;
import com.newzkl.platform.plugin.blockchain.model.dto.BlockEvidenceDTO;
import com.newzkl.platform.base.common.ddd.model.enums.blockchain.BlockchainEnum.BizType;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * {@code AbstractEvidenceNodeHandler} 模板流程测试
 *
 * <p>用最小 Stub 子类驱动 build 模板: 验证业务编号提取/委托参数/兜底回填各分支,
 * 业务单据查询与组装属子类职责, 由各节点自测</p>
 *
 * @author noah
 */
@DisplayName("节点基类: 提取业务编号委托 assemble, 兜底回填 bizNo")
class AbstractEvidenceNodeHandlerTest {

    /**
     * 最小 Stub 子类, 记录委托入参并产出固定记录
     */
    private static class TestHandler extends AbstractEvidenceNodeHandler {

        /**
         * assemble 收到的业务编号 (委托断言用)
         */
        final List<String> receivedBizNos = new ArrayList<>();

        /**
         * 置 true 时 assemble 返回 empty (过滤场景)
         */
        boolean filtered = false;

        TestHandler() {
        }

        @Override
        public String event() {
            return "test:event";
        }

        @Override
        protected String bizNoField() {
            return "spuId";
        }

        @Override
        protected Optional<BlockEvidenceDTO> assemble(String bizNo) {
            receivedBizNos.add(bizNo);
            if (filtered) {
                return Optional.empty();
            }
            BlockEvidenceDTO record = new BlockEvidenceDTO();
            record.setBizType(BizType.GOODS_AUDIT);
            // 故意设置错误 bizNo, 验证基类兜底覆盖
            record.setBizNo("wrong");
            record.setSummary("组装摘要-" + bizNo);
            return Optional.of(record);
        }
    }

    @Test
    @DisplayName("模板流程: 提取 bizNo 委托 assemble, 基类兜底回填覆盖子类同名设置")
    void build_extractsAndBackfillsBizNo() {
        TestHandler handler = new TestHandler();
        String message = "{\"spuId\":9527}";

        Optional<BlockEvidenceDTO> record = handler.build(new JSONObject(message));

        assertTrue(record.isPresent());
        assertEquals(List.of("9527"), handler.receivedBizNos);
        assertEquals("9527", record.get().getBizNo());
        assertEquals(BizType.GOODS_AUDIT, record.get().getBizType());
        assertEquals("组装摘要-9527", record.get().getSummary());
    }

    @Test
    @DisplayName("负载缺业务编号字段: 返回 empty 且不委托 assemble")
    void build_missingBizNo_returnsEmptyWithoutAssemble() {
        TestHandler handler = new TestHandler();

        Optional<BlockEvidenceDTO> record = handler.build(new JSONObject("{}"));

        assertTrue(record.isEmpty());
        assertTrue(handler.receivedBizNos.isEmpty());
    }

    @Test
    @DisplayName("业务编号空白字符串: 同缺失处理")
    void build_blankBizNo_returnsEmpty() {
        TestHandler handler = new TestHandler();

        Optional<BlockEvidenceDTO> record = handler.build(new JSONObject("{\"spuId\":\"\"}"));

        assertTrue(record.isEmpty());
        assertTrue(handler.receivedBizNos.isEmpty());
    }

    @Test
    @DisplayName("子类过滤场景返回 empty: 不产生脏记录")
    void build_assembleFiltered_returnsEmpty() {
        TestHandler handler = new TestHandler();
        handler.filtered = true;

        Optional<BlockEvidenceDTO> record = handler.build(new JSONObject("{\"spuId\":9527}"));

        assertTrue(record.isEmpty());
    }
}
