package com.newzkl.platform.plugin.notification.model.enums;

import com.newzkl.platform.base.common.ddd.model.enums.blockchain.BlockchainEnum;
import com.newzkl.platform.plugin.notification.model.event.AiTaskFinishEvent;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * {@link DynamicEnum} 事件映射表测试
 *
 * <p>事件侧只映射逐条展示类型, 统计类型由汇总 Job 按 statSource 口径聚合, 不落隐藏行</p>
 *
 * @author noah
 */
@DisplayName("动态类型事件映射")
class DynamicEnumTest {

    @Test
    @DisplayName("商品审核上链映射商品名+SPU两条逐条行")
    void onChainGoods() {
        assertEquals(List.of(101, 102),
                DynamicEnum.Type.fromOnChain(BlockchainEnum.BizType.GOODS_AUDIT).stream().map(DynamicEnum.Type::getCode).toList());
    }

    @Test
    @DisplayName("订单支付上链映射两条凭证行")
    void onChainPay() {
        assertEquals(List.of(111, 112),
                DynamicEnum.Type.fromOnChain(BlockchainEnum.BizType.ORDER_PAY).stream().map(DynamicEnum.Type::getCode).toList());
    }

    @Test
    @DisplayName("订单结算上链映射结算+全链路终结两条逐条行")
    void onChainSettle() {
        assertEquals(List.of(123, 124),
                DynamicEnum.Type.fromOnChain(BlockchainEnum.BizType.ORDER_SETTLE).stream().map(DynamicEnum.Type::getCode).toList());
    }

    @Test
    @DisplayName("核验未通过不产生任何动态")
    void verifyFailEmpty() {
        assertTrue(DynamicEnum.Type.fromVerify(BlockchainEnum.VerifyResult.FAIL, BlockchainEnum.BizType.GOODS_AUDIT).isEmpty());
    }

    @Test
    @DisplayName("商品核验通过只映射商品核验行")
    void verifyGoodsPass() {
        assertEquals(List.of(202),
                DynamicEnum.Type.fromVerify(BlockchainEnum.VerifyResult.PASS, BlockchainEnum.BizType.GOODS_AUDIT).stream().map(DynamicEnum.Type::getCode).toList());
    }

    @Test
    @DisplayName("订单核验通过只映射订单核验行")
    void verifyOrderPass() {
        assertEquals(List.of(203),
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
    @DisplayName("AI详情页套图完成映射供应商营销图逐条行")
    void aiDetailImage() {
        assertEquals(List.of(301),
                DynamicEnum.Type.fromAi(AiTaskFinishEvent.SCENE_IMAGE_DETAIL, null).stream()
                        .map(DynamicEnum.Type::getCode).toList());
    }

    @Test
    @DisplayName("AI场景图完成映射场景图逐条行")
    void aiSceneImage() {
        assertEquals(List.of(302),
                DynamicEnum.Type.fromAi(AiTaskFinishEvent.SCENE_IMAGE_SCENE, null).stream()
                        .map(DynamicEnum.Type::getCode).toList());
    }

    @Test
    @DisplayName("AI主图套图完成有SPU映射主图优化, 无SPU退供应商商品图")
    void aiMainImage() {
        assertEquals(List.of(303),
                DynamicEnum.Type.fromAi(AiTaskFinishEvent.SCENE_IMAGE_MAIN, 6234L).stream()
                        .map(DynamicEnum.Type::getCode).toList());
        assertEquals(List.of(311),
                DynamicEnum.Type.fromAi(AiTaskFinishEvent.SCENE_IMAGE_MAIN, null).stream()
                        .map(DynamicEnum.Type::getCode).toList());
    }

    @Test
    @DisplayName("AI生视频完成有SPU映射带货视频+供应商推广+SPU讲解, 无SPU跳过讲解行")
    void aiVideo() {
        assertEquals(List.of(306, 304, 305),
                DynamicEnum.Type.fromAi(AiTaskFinishEvent.SCENE_VIDEO, 6243L).stream()
                        .map(DynamicEnum.Type::getCode).toList());
        assertEquals(List.of(306, 304),
                DynamicEnum.Type.fromAi(AiTaskFinishEvent.SCENE_VIDEO, null).stream()
                        .map(DynamicEnum.Type::getCode).toList());
    }

    @Test
    @DisplayName("AI标题完成有SPU映射SPU标题方案, 无SPU退供应商标题")
    void aiTitle() {
        assertEquals(List.of(307),
                DynamicEnum.Type.fromAi(AiTaskFinishEvent.SCENE_TITLE, 4234L).stream()
                        .map(DynamicEnum.Type::getCode).toList());
        assertEquals(List.of(310),
                DynamicEnum.Type.fromAi(AiTaskFinishEvent.SCENE_TITLE, null).stream()
                        .map(DynamicEnum.Type::getCode).toList());
    }

    @Test
    @DisplayName("AI其余生图场景落供应商商品图逐条行, 未知场景不落任何动态")
    void aiOtherAndUnknownScene() {
        assertEquals(List.of(311), DynamicEnum.Type.fromAi(AiTaskFinishEvent.SCENE_IMAGE_WHITE_BG, null).stream()
                .map(DynamicEnum.Type::getCode).toList());
        assertEquals(List.of(311), DynamicEnum.Type.fromAi(AiTaskFinishEvent.SCENE_IMAGE_DESIGN, null).stream()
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

    @Test
    @DisplayName("统计类型聚合口径: 计数/去重单号/最大高度/任务计次各归其位")
    void statSourceAggModes() {
        assertEquals(DynamicEnum.AggMode.COUNT, DynamicEnum.Type.statSource(DynamicEnum.Type.GOODS_CHAIN_DAILY).mode());
        assertEquals(List.of(101), DynamicEnum.Type.statSource(DynamicEnum.Type.GOODS_CHAIN_DAILY).sources().stream().map(DynamicEnum.Type::getCode).toList());

        assertEquals(DynamicEnum.AggMode.MAX_METRIC, DynamicEnum.Type.statSource(DynamicEnum.Type.BLOCK_HEIGHT_DAILY).mode());
        List<Integer> onChainCodes = DynamicEnum.Type.statSource(DynamicEnum.Type.BLOCK_HEIGHT_DAILY).sources().stream().map(DynamicEnum.Type::getCode).toList();
        assertTrue(onChainCodes.containsAll(List.of(101, 111, 121, 123, 124)));
        assertTrue(onChainCodes.stream().allMatch(code -> code >= 100 && code < 200));

        assertEquals(DynamicEnum.AggMode.COUNT, DynamicEnum.Type.statSource(DynamicEnum.Type.VERIFY_BATCH_DAILY).mode());
        assertEquals(List.of(201, 202, 203), DynamicEnum.Type.statSource(DynamicEnum.Type.VERIFY_BATCH_DAILY).sources().stream().map(DynamicEnum.Type::getCode).toList());

        assertEquals(DynamicEnum.AggMode.DISTINCT_BIZ_NO, DynamicEnum.Type.statSource(DynamicEnum.Type.AI_TITLE_DAILY).mode());
        assertEquals(List.of(307, 310), DynamicEnum.Type.statSource(DynamicEnum.Type.AI_TITLE_DAILY).sources().stream().map(DynamicEnum.Type::getCode).toList());

        assertEquals(DynamicEnum.AggMode.TASK_COUNT, DynamicEnum.Type.statSource(DynamicEnum.Type.AI_TASK_SUMMARY_DAILY).mode());
        List<Integer> aiCodes = DynamicEnum.Type.statSource(DynamicEnum.Type.AI_TASK_SUMMARY_DAILY).sources().stream().map(DynamicEnum.Type::getCode).toList();
        assertTrue(aiCodes.containsAll(List.of(301, 302, 303, 304, 305, 306, 307, 310, 311)));
        assertTrue(aiCodes.stream().allMatch(code -> code >= 300 && code < 400));
    }

    @Test
    @DisplayName("逐条类型无聚合口径, 快速失败")
    void statSourceRejectsItem() {
        assertThrows(IllegalStateException.class, () -> DynamicEnum.Type.statSource(DynamicEnum.Type.LOGISTICS_SIGNED));
    }
}
