package com.newzkl.platform.plugin.notification.model.enums;

import com.newzkl.platform.base.common.ddd.model.enums.blockchain.BlockchainEnum;
import com.newzkl.platform.plugin.notification.model.event.AiTaskFinishEvent;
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

    @Test
    @DisplayName("AI详情页套图完成映射供应商营销图+AI任务汇总")
    void aiDetailImage() {
        assertEquals(List.of(301, 309),
                DynamicEnum.Type.fromAi(AiTaskFinishEvent.SCENE_IMAGE_DETAIL, null).stream()
                        .map(DynamicEnum.Type::getCode).toList());
    }

    @Test
    @DisplayName("AI场景图完成映射场景图+AI任务汇总")
    void aiSceneImage() {
        assertEquals(List.of(302, 309),
                DynamicEnum.Type.fromAi(AiTaskFinishEvent.SCENE_IMAGE_SCENE, null).stream()
                        .map(DynamicEnum.Type::getCode).toList());
    }

    @Test
    @DisplayName("AI主图套图完成有SPU映射主图优化+AI任务汇总")
    void aiMainImageWithSpu() {
        assertEquals(List.of(303, 309),
                DynamicEnum.Type.fromAi(AiTaskFinishEvent.SCENE_IMAGE_MAIN, 6234L).stream()
                        .map(DynamicEnum.Type::getCode).toList());
    }

    @Test
    @DisplayName("AI主图套图完成无SPU只落AI任务汇总")
    void aiMainImageWithoutSpu() {
        assertEquals(List.of(309),
                DynamicEnum.Type.fromAi(AiTaskFinishEvent.SCENE_IMAGE_MAIN, null).stream()
                        .map(DynamicEnum.Type::getCode).toList());
    }

    @Test
    @DisplayName("AI生视频完成有SPU映射带货视频+供应商推广+SPU讲解+AI任务汇总")
    void aiVideoWithSpu() {
        assertEquals(List.of(306, 304, 305, 309),
                DynamicEnum.Type.fromAi(AiTaskFinishEvent.SCENE_VIDEO, 6243L).stream()
                        .map(DynamicEnum.Type::getCode).toList());
    }

    @Test
    @DisplayName("AI生视频完成无SPU跳过SPU讲解行")
    void aiVideoWithoutSpu() {
        assertEquals(List.of(306, 304, 309),
                DynamicEnum.Type.fromAi(AiTaskFinishEvent.SCENE_VIDEO, null).stream()
                        .map(DynamicEnum.Type::getCode).toList());
    }

    @Test
    @DisplayName("AI标题完成有SPU映射标题方案+标题单日+AI任务汇总")
    void aiTitleWithSpu() {
        assertEquals(List.of(307, 308, 309),
                DynamicEnum.Type.fromAi(AiTaskFinishEvent.SCENE_TITLE, 4234L).stream()
                        .map(DynamicEnum.Type::getCode).toList());
    }

    @Test
    @DisplayName("AI标题完成无SPU只落标题单日+AI任务汇总")
    void aiTitleWithoutSpu() {
        assertEquals(List.of(308, 309),
                DynamicEnum.Type.fromAi(AiTaskFinishEvent.SCENE_TITLE, null).stream()
                        .map(DynamicEnum.Type::getCode).toList());
    }

    @Test
    @DisplayName("AI其他生图场景只落AI任务汇总, 未知场景不落任何动态")
    void aiOtherAndUnknownScene() {
        assertEquals(List.of(309), DynamicEnum.Type.fromAi(AiTaskFinishEvent.SCENE_IMAGE_WHITE_BG, null).stream()
                .map(DynamicEnum.Type::getCode).toList());
        assertEquals(List.of(309), DynamicEnum.Type.fromAi(AiTaskFinishEvent.SCENE_IMAGE_DESIGN, null).stream()
                .map(DynamicEnum.Type::getCode).toList());
        assertTrue(DynamicEnum.Type.fromAi(null, null).isEmpty());
        assertTrue(DynamicEnum.Type.fromAi("UNKNOWN", null).isEmpty());
    }

    @Test
    @DisplayName("AI统计类型进入单日汇总集合")
    void aiStatTypes() {
        assertTrue(DynamicEnum.Type.statTypes().contains(DynamicEnum.Type.AI_TITLE_DAILY));
        assertTrue(DynamicEnum.Type.statTypes().contains(DynamicEnum.Type.AI_TASK_SUMMARY_DAILY));
    }
}
