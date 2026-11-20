package com.newzkl.platform.plugin.notification.dynamic.model.enums;

import com.newzkl.platform.base.common.ddd.model.enums.blockchain.BlockchainEnum;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * {@link DynamicEnum} 事件映射表测试
 *
 * @author noah
 */
@DisplayName("动态类型事件映射")
class DynamicEnumTest {

    @Test
    @DisplayName("商品审核上链映射逐条+SPU+单日统计+区块高度四条")
    void onChainGoods() {
        assertEquals(List.of(101, 102, 103, 130),
                DynamicEnum.Type.fromOnChain(BlockchainEnum.BizType.GOODS_AUDIT).stream().map(DynamicEnum.Type::getCode).toList());
    }

    @Test
    @DisplayName("订单支付上链映射两条凭证+区块高度")
    void onChainPay() {
        assertEquals(List.of(111, 112, 130),
                DynamicEnum.Type.fromOnChain(BlockchainEnum.BizType.ORDER_PAY).stream().map(DynamicEnum.Type::getCode).toList());
    }

    @Test
    @DisplayName("订单结算上链映射结算+全链路终结+区块高度")
    void onChainSettle() {
        assertEquals(List.of(123, 124, 130),
                DynamicEnum.Type.fromOnChain(BlockchainEnum.BizType.ORDER_SETTLE).stream().map(DynamicEnum.Type::getCode).toList());
    }

    @Test
    @DisplayName("核验未通过不产生任何动态")
    void verifyFailEmpty() {
        assertTrue(DynamicEnum.Type.fromVerify(BlockchainEnum.VerifyResult.FAIL, BlockchainEnum.BizType.GOODS_AUDIT).isEmpty());
    }

    @Test
    @DisplayName("商品核验通过映射商品核验+批量核验统计")
    void verifyGoodsPass() {
        assertEquals(List.of(202, 210),
                DynamicEnum.Type.fromVerify(BlockchainEnum.VerifyResult.PASS, BlockchainEnum.BizType.GOODS_AUDIT).stream().map(DynamicEnum.Type::getCode).toList());
    }

    @Test
    @DisplayName("订单核验通过映射订单核验+批量核验统计")
    void verifyOrderPass() {
        assertEquals(List.of(203, 210),
                DynamicEnum.Type.fromVerify(BlockchainEnum.VerifyResult.PASS, BlockchainEnum.BizType.ORDER_PAY).stream().map(DynamicEnum.Type::getCode).toList());
    }

    @Test
    @DisplayName("编码反查枚举命中各场景值")
    void of() {
        assertEquals(DynamicEnum.Type.GOODS_CHAIN_DETAIL, DynamicEnum.Type.of(101));
        assertEquals(DynamicEnum.Type.BLOCK_HEIGHT_DAILY, DynamicEnum.Type.of(130));
        assertEquals(DynamicEnum.Type.VERIFY_BATCH_DAILY, DynamicEnum.Type.of(210));
    }
}
