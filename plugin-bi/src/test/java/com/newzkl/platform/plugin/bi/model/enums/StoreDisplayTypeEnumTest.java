package com.newzkl.platform.plugin.bi.model.enums;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.Arrays;
import java.util.HashSet;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * {@code StoreDisplayTypeEnum} 门店展示指标枚举测试
 *
 * <p>钉死编码反查、归属块过滤与上链双落点(TRADE_NODES/TRUSTED_EVIDENCE 同时可从 DATAFLOW 取到)</p>
 *
 * @author noah
 */
@DisplayName("门店展示指标枚举")
class StoreDisplayTypeEnumTest {

    @Test
    @DisplayName("ofCode 按编码反查并返回归属块")
    void ofCodeReturnsEnumWithTarget() {
        StoreDisplayTypeEnum type = StoreDisplayTypeEnum.ofCode("PAGE_EXPOSE");
        assertEquals(StoreDisplayTypeEnum.PAGE_EXPOSE, type);
        assertEquals(StoreDisplayTypeEnum.StoreDisplayTarget.DATAFLOW, type.getTarget());
        assertEquals("PAGE_EXPOSE", type.getCode());
    }

    @Test
    @DisplayName("ofCode 未匹配编码抛 IllegalArgumentException")
    void ofCodeThrowsOnUnknownCode() {
        assertThrows(IllegalArgumentException.class, () -> StoreDisplayTypeEnum.ofCode("NOT_EXIST"));
        assertThrows(IllegalArgumentException.class, () -> StoreDisplayTypeEnum.ofCode(null));
    }

    @Test
    @DisplayName("listByTarget(DATASET) 恰好 6 项且全部归属 DATASET")
    void listByDatasetHasSixItems() {
        List<StoreDisplayTypeEnum> list =
                StoreDisplayTypeEnum.listByTarget(StoreDisplayTypeEnum.StoreDisplayTarget.DATASET);
        assertEquals(6, list.size());
        assertTrue(list.stream().allMatch(item ->
                item.getTarget() == StoreDisplayTypeEnum.StoreDisplayTarget.DATASET));
    }

    @Test
    @DisplayName("listByTarget(DATAFLOW) 含 10 个原生项与 2 个上链双落点项, 顺序为配置页展示序")
    void listByDataflowIncludesDualOnchainItems() {
        List<StoreDisplayTypeEnum> list =
                StoreDisplayTypeEnum.listByTarget(StoreDisplayTypeEnum.StoreDisplayTarget.DATAFLOW);
        assertEquals(12, list.size());
        assertTrue(list.contains(StoreDisplayTypeEnum.TRADE_NODES));
        assertTrue(list.contains(StoreDisplayTypeEnum.TRUSTED_EVIDENCE));
        assertEquals(StoreDisplayTypeEnum.PAGE_EXPOSE, list.get(0));
        assertEquals(StoreDisplayTypeEnum.SETTLE, list.get(9));
    }

    @Test
    @DisplayName("listByTarget(ONCHAIN) 只含 target=ONCHAIN 的 2 项")
    void listByOnchainOnlyOnchainTarget() {
        List<StoreDisplayTypeEnum> list =
                StoreDisplayTypeEnum.listByTarget(StoreDisplayTypeEnum.StoreDisplayTarget.ONCHAIN);
        assertEquals(2, list.size());
        assertTrue(list.stream().allMatch(item ->
                item.getTarget() == StoreDisplayTypeEnum.StoreDisplayTarget.ONCHAIN));
    }

    @Test
    @DisplayName("全部编码唯一")
    void codesAreUnique() {
        List<String> codes = Arrays.stream(StoreDisplayTypeEnum.values())
                .map(StoreDisplayTypeEnum::getCode).toList();
        assertEquals(codes.size(), new HashSet<>(codes).size());
    }
}
