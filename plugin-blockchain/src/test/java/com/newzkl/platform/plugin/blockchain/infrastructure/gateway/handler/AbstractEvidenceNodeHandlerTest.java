package com.newzkl.platform.plugin.blockchain.infrastructure.gateway.handler;

import cn.hutool.json.JSONObject;
import com.newzkl.platform.plugin.blockchain.model.dto.BlockEvidenceDTO;
import com.newzkl.platform.base.common.ddd.model.enums.blockchain.BlockchainEnum.BizType;
import com.newzkl.platform.base.common.ddd.model.enums.finance.PurseEnum;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * {@code AbstractEvidenceNodeHandler} 模板流程测试
 *
 * <p>用最小 Stub 子类驱动 build 模板: 验证业务编号提取/委托参数/逐条兜底回填/空列表与异常降级各分支,
 * 聚合查询与角色归属组装属子类职责, 由各节点自测</p>
 *
 * @author noah
 */
@DisplayName("节点基类: 提取业务编号委托组装, 逐条兜底回填 bizNo, 空列表/异常降级")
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
         * 置 true 时组装返回空列表 (单据未命中场景)
         */
        boolean aggregateMissing = false;

        /**
         * 置 true 时组装抛异常 (查询故障场景)
         */
        boolean queryExplodes = false;

        TestHandler() {
            super(BizType.GOODS_AUDIT, "spuId");
        }

        @Override
        protected List<BlockEvidenceDTO> assemble(String bizNo, JSONObject payload) {
            receivedBizNos.add(bizNo);
            if (queryExplodes) {
                throw new IllegalStateException("db down");
            }
            if (aggregateMissing) {
                return List.of();
            }
            return List.of(newRecord(PurseEnum.User.SUPPLIER, 66L, "组装摘要-" + bizNo));
        }
    }

    @Test
    @DisplayName("模板流程: 提取 bizNo 委托组装, 骨架成型并兜底回填覆盖子类同名设置")
    void build_extractsAndBackfillsBizNo() {
        TestHandler handler = new TestHandler();
        String message = "{\"spuId\":9527}";

        List<BlockEvidenceDTO> records = handler.build(new JSONObject(message));

        assertEquals(1, records.size());
        assertEquals(List.of("9527"), handler.receivedBizNos);
        BlockEvidenceDTO record = records.get(0);
        assertEquals("9527", record.getBizNo());
        assertEquals(BizType.GOODS_AUDIT, record.getBizType());
        assertEquals(PurseEnum.User.SUPPLIER.getCode(), record.getAccountType());
        assertEquals(66L, record.getAccountId());
        assertEquals("组装摘要-9527", record.getSummary());
    }

    @Test
    @DisplayName("event 默认取 bizType 的事件键")
    void event_defaultsToBizTypeEvent() {
        TestHandler handler = new TestHandler();

        assertEquals(BizType.GOODS_AUDIT.getEvent(), handler.event());
    }

    @Test
    @DisplayName("负载缺业务编号字段: 返回空列表且不委托组装")
    void build_missingBizNo_returnsEmptyWithoutAssemble() {
        TestHandler handler = new TestHandler();

        List<BlockEvidenceDTO> records = handler.build(new JSONObject("{}"));

        assertTrue(records.isEmpty());
        assertTrue(handler.receivedBizNos.isEmpty());
    }

    @Test
    @DisplayName("业务编号空白字符串: 同缺失处理")
    void build_blankBizNo_returnsEmpty() {
        TestHandler handler = new TestHandler();

        List<BlockEvidenceDTO> records = handler.build(new JSONObject("{\"spuId\":\"\"}"));

        assertTrue(records.isEmpty());
        assertTrue(handler.receivedBizNos.isEmpty());
    }

    @Test
    @DisplayName("业务单据未命中(组装空列表): 降级空列表不产生脏记录")
    void build_aggregateMissing_returnsEmpty() {
        TestHandler handler = new TestHandler();
        handler.aggregateMissing = true;

        List<BlockEvidenceDTO> records = handler.build(new JSONObject("{\"spuId\":9527}"));

        assertTrue(records.isEmpty());
    }

    @Test
    @DisplayName("组装异常: 降级空列表不阻断发送")
    void build_assembleThrows_returnsEmpty() {
        TestHandler handler = new TestHandler();
        handler.queryExplodes = true;

        List<BlockEvidenceDTO> records = handler.build(new JSONObject("{\"spuId\":9527}"));

        assertTrue(records.isEmpty());
    }
}
