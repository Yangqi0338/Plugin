package com.newzkl.platform.plugin.audit.action.cmd;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * 工单审批执行命令测试
 *
 * <p>锁定审核页 `editCommand` JSON 串与老 `skuSalePrice` 入参两条价格的解析口径。</p>
 *
 * @author KC
 */
@DisplayName("SPU 工单审批命令")
class SpuWorkTableExecuteCommandTest {

    @Test
    @DisplayName("审核价: 解析 editCommand JSON 串")
    void shouldResolveSalePriceFromEditCommand() {
        SpuWorkTableExecuteCommand command = new SpuWorkTableExecuteCommand(
                1L, null, "{\"11\":9.9,\"new-1\":\"12.50\"}");

        Map<String, String> result = command.resolveSkuSalePrice();

        assertEquals("9.9", result.get("11"));
        assertEquals("12.50", result.get("new-1"));
    }

    @Test
    @DisplayName("审核价: 兼容老 skuSalePrice 入参")
    void shouldPreferExplicitSalePriceMap() {
        SpuWorkTableExecuteCommand command = new SpuWorkTableExecuteCommand(
                1L, Map.of("11", "8.80"), "{\"11\":9.9}");

        assertEquals(Map.of("11", "8.80"), command.resolveSkuSalePrice());
    }

    @Test
    @DisplayName("审核价: 两条入口都为空返回空 Map")
    void shouldReturnEmptyWhenNoSalePrice() {
        assertTrue(new SpuWorkTableExecuteCommand(1L, null, null).resolveSkuSalePrice().isEmpty());
    }
}
