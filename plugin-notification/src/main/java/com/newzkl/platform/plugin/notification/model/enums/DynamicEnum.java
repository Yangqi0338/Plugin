package com.newzkl.platform.plugin.notification.model.enums;

import com.baomidou.mybatisplus.annotation.EnumValue;
import com.fasterxml.jackson.annotation.JsonValue;
import com.newzkl.platform.base.common.core.model.enums.IEnum;
import com.newzkl.platform.base.common.ddd.model.enums.blockchain.BlockchainEnum;
import com.newzkl.platform.plugin.notification.model.event.AiTaskFinishEvent;
import lombok.AllArgsConstructor;
import lombok.Getter;

import java.util.List;
import java.util.stream.Stream;

/**
 * 智能可信动态相关枚举
 *
 * @author noah
 */
public class DynamicEnum {

    private DynamicEnum() {
    }

    /**
     * 展示策略
     */
    @Getter
    @AllArgsConstructor
    public enum Strategy implements IEnum<Integer> {
        /** 逐条展示 */
        ITEM(1, "逐条"),
        /** 单日统计, 原始行隐藏由汇总 Job 聚合 */
        STAT(2, "单日统计"),
        ;
        @EnumValue
        @JsonValue
        private final Integer code;
        private final String value;
    }

    /**
     * 行种类
     */
    @Getter
    @AllArgsConstructor
    public enum Kind implements IEnum<Integer> {
        /** 原始行 */
        RAW(1, "原始行"),
        /** 汇总行 */
        SUMMARY(2, "汇总行"),
        ;
        @EnumValue
        @JsonValue
        private final Integer code;
        private final String value;
    }

    /**
     * 动态类型
     *
     * <p>编码分段: 1xx 上链场景(blockchain:on), 2xx 核验场景(blockchain:verify, 仅通过), 3xx AI 场景(ai:task:finish)</p>
     */
    @Getter
    @AllArgsConstructor
    public enum Type implements IEnum<Integer> {
        // ===== 1xx 上链场景(tag=blockchain:on)=====
        /** 商品上链-商品名 */
        GOODS_CHAIN_DETAIL(101, Strategy.ITEM, 2, 4, "商品上链-商品名", "商品 {subject} 已完成可信登记"),
        /** 商品上链-SPU */
        GOODS_CHAIN_SPU(102, Strategy.ITEM, 3, 4, "商品上链-SPU", "商品 [{displayNo}] 已生成区块链存证凭证"),
        /** 商品上链-单日 */
        GOODS_CHAIN_DAILY(103, Strategy.STAT, 0, 0, "商品上链-单日", "今日已有 [{metric}] 件商品完成可信登记"),
        /** 订单支付凭证 */
        PAY_CERT(111, Strategy.ITEM, 2, 4, "订单支付凭证", "订单 [{displayNo}] 支付凭证已上链"),
        /** 订单支付存证 */
        PAY_EVIDENCE(112, Strategy.ITEM, 2, 4, "订单支付存证", "订单 [{displayNo}] 支付凭证信息已完成可信存证"),
        /** 物流发货 */
        LOGISTICS_DELIVERY(120, Strategy.ITEM, 2, 4, "物流发货", "物流存证 订单 [{displayNo}] 发货信息已上链"),
        /** 物流签收 */
        LOGISTICS_SIGNED(121, Strategy.ITEM, 2, 4, "物流签收", "物流存证 订单 [{displayNo}] 物流签收信息已上链"),
        /** 确认收货 */
        ORDER_RECEIVE(122, Strategy.ITEM, 2, 4, "确认收货", "订单存证 订单 [{displayNo}] 确认收货信息已完成存证"),
        /** 订单结算 */
        ORDER_SETTLE(123, Strategy.ITEM, 2, 4, "订单结算", "结算存证 结算单 [{displayNo}] 结算信息已上链"),
        /** 全链路完成 */
        FULL_CHAIN(124, Strategy.ITEM, 2, 4, "全链路完成", "可信履约 订单 [{displayNo}] 已完成支付、发货、签收及结算全链路存证"),
        /** 区块高度 */
        BLOCK_HEIGHT_DAILY(130, Strategy.STAT, 0, 0, "区块高度", "区块 {metric} 新一批业务数据已完成上链确认"),
        // ===== 2xx 核验场景(tag=blockchain:verify, 仅通过)=====
        /** 凭证核验 */
        EVIDENCE_VERIFY(201, Strategy.ITEM, 2, 4, "凭证核验", "可信核验 存证凭证 [{displayNo}] 核验通过"),
        /** 商品核验 */
        GOODS_VERIFY(202, Strategy.ITEM, 3, 4, "商品核验", "可信核验 商品 [{displayNo}] 可信核验通过, 数据无异常"),
        /** 订单核验 */
        ORDER_VERIFY(203, Strategy.ITEM, 2, 4, "订单核验", "可信核验 订单 [{displayNo}] 全链路存证核验通过"),
        /** 批量核验 */
        VERIFY_BATCH_DAILY(210, Strategy.STAT, 0, 0, "批量核验", "可信核验 今日已完成 {metric} 次存证核验"),
        // ===== 3xx AI 场景(tag=ai:task:finish, 仅成功)=====
        /** AI生图-供应商营销图 */
        AI_IMAGE_SUPPLIER(301, Strategy.ITEM, 2, 2, "AI生图-供应商营销图", "AI生图 供应商（{displayNo}）已生成（{metric}）张商品营销图"),
        /** AI生图-场景图 */
        AI_IMAGE_SCENE(302, Strategy.ITEM, 0, 0, "AI生图-场景图", "AI生图（{metric}）张商品场景图已生成并保存至素材库"),
        /** AI生图-SPU主图优化 */
        AI_IMAGE_MAIN_OPT(303, Strategy.ITEM, 3, 4, "AI生图-SPU主图优化", "AI生图 商品（{displayNo}）主图优化任务已完成"),
        /** AI生视频-供应商推广视频 */
        AI_VIDEO_SUPPLIER(304, Strategy.ITEM, 2, 2, "AI生视频-供应商推广视频", "AI视频 供应商（{displayNo}）已生成（{metric}）条商品推广视频"),
        /** AI生视频-SPU讲解视频 */
        AI_VIDEO_SPU(305, Strategy.ITEM, 3, 4, "AI生视频-SPU讲解视频", "AI视频 商品（{displayNo}）讲解视频生成完成"),
        /** AI生视频-带货视频批次 */
        AI_VIDEO_BATCH(306, Strategy.ITEM, 0, 0, "AI生视频-带货视频批次", "AI视频（{duration}）秒带货视频 ×（{metric}）已生成并加入素材库"),
        /** AI标题-SPU标题方案 */
        AI_TITLE_SPU(307, Strategy.ITEM, 3, 4, "AI标题-SPU标题方案", "AI助手 商品（{displayNo}）已生成 {metric} 组标题方案"),
        /** AI标题-单日 */
        AI_TITLE_DAILY(308, Strategy.STAT, 0, 0, "AI标题-单日", "AI助手 今日已生成（{metric}）组商品标题建议"),
        /** AI任务汇总-单日 */
        AI_TASK_SUMMARY_DAILY(309, Strategy.STAT, 0, 0, "AI任务汇总-单日", "AI任务 今日已完成（{metric}）次商品智能创作"),
        ;
        @EnumValue
        @JsonValue
        private final Integer code;
        /** 展示策略 */
        private final Strategy strategy;
        /** 展示码保留头部位数, 统计类型为 0 */
        private final int headKeep;
        /** 展示码保留尾部位数, 统计类型为 0 */
        private final int tailKeep;
        private final String value;
        /** 文案模板, 占位符 {displayNo} {subject} {metric} 查询侧脱敏渲染 */
        private final String template;

        /**
         * 根据类型编码获取枚举
         *
         * @param code 类型编码
         * @return 匹配的枚举, 空码或无匹配返回 null
         */
        public static Type of(Integer code) {
            if (code == null) {
                return null;
            }
            return Stream.of(values())
                    .filter(type -> type.getCode().equals(code))
                    .findFirst()
                    .orElse(null);
        }

        /**
         * 上链事件映射的动态类型集合
         *
         * @param bizType 存证业务类型
         * @return 映射的 1..N 个类型, 统计类型落隐藏原始行由汇总 Job 聚合
         */
        public static List<Type> fromOnChain(BlockchainEnum.BizType bizType) {
            return switch (bizType) {
                case GOODS_AUDIT -> List.of(GOODS_CHAIN_DETAIL, GOODS_CHAIN_SPU, GOODS_CHAIN_DAILY, BLOCK_HEIGHT_DAILY);
                case ORDER_PAY -> List.of(PAY_CERT, PAY_EVIDENCE, BLOCK_HEIGHT_DAILY);
                case LOGISTICS_DELIVERY -> List.of(LOGISTICS_DELIVERY, BLOCK_HEIGHT_DAILY);
                case LOGISTICS_SIGNED -> List.of(LOGISTICS_SIGNED, BLOCK_HEIGHT_DAILY);
                case ORDER_RECEIVE -> List.of(ORDER_RECEIVE, BLOCK_HEIGHT_DAILY);
                case ORDER_SETTLE -> List.of(ORDER_SETTLE, FULL_CHAIN, BLOCK_HEIGHT_DAILY);
            };
        }

        /**
         * 全部单日统计类型
         *
         * @return 统计类型集合, 供汇总 Job 逐类型聚合
         */
        public static List<Type> statTypes() {
            return Stream.of(values())
                    .filter(type -> type.getStrategy() == Strategy.STAT)
                    .toList();
        }

        /**
         * 核验事件映射的动态类型集合
         *
         * @param result  核验结果, 未通过不产生任何动态
         * @param bizType 存证业务类型
         * @return 映射的 1..N 个类型
         */
        public static List<Type> fromVerify(BlockchainEnum.VerifyResult result, BlockchainEnum.BizType bizType) {
            if (result != BlockchainEnum.VerifyResult.PASS) {
                return List.of();
            }
            return switch (bizType) {
                case GOODS_AUDIT -> List.of(GOODS_VERIFY, VERIFY_BATCH_DAILY);
                case ORDER_PAY, LOGISTICS_DELIVERY, LOGISTICS_SIGNED, ORDER_RECEIVE, ORDER_SETTLE ->
                        List.of(ORDER_VERIFY, VERIFY_BATCH_DAILY);
            };
        }

        /**
         * AI 任务完成事件映射的动态类型集合
         *
         * <p>每个成功事件恒含 AI 任务汇总隐藏行; 场景无 SPU 绑定时跳过依赖 SPU 展示码的逐条行;
         * 视频按批次事件映射带货视频、供应商推广与讲解视频三类</p>
         *
         * @param scene 完成事件场景代码
         * @param spuId 关联商品 ID, 可空
         * @return 映射的 1..N 个类型, 未知场景返回空集合
         */
        public static List<Type> fromAi(String scene, Long spuId) {
            return switch (scene == null ? "" : scene) {
                case AiTaskFinishEvent.SCENE_IMAGE_DETAIL -> List.of(AI_IMAGE_SUPPLIER, AI_TASK_SUMMARY_DAILY);
                case AiTaskFinishEvent.SCENE_IMAGE_SCENE -> List.of(AI_IMAGE_SCENE, AI_TASK_SUMMARY_DAILY);
                case AiTaskFinishEvent.SCENE_IMAGE_MAIN -> spuId == null
                        ? List.of(AI_TASK_SUMMARY_DAILY)
                        : List.of(AI_IMAGE_MAIN_OPT, AI_TASK_SUMMARY_DAILY);
                case AiTaskFinishEvent.SCENE_TITLE -> spuId == null
                        ? List.of(AI_TITLE_DAILY, AI_TASK_SUMMARY_DAILY)
                        : List.of(AI_TITLE_SPU, AI_TITLE_DAILY, AI_TASK_SUMMARY_DAILY);
                case AiTaskFinishEvent.SCENE_VIDEO -> spuId == null
                        ? List.of(AI_VIDEO_BATCH, AI_VIDEO_SUPPLIER, AI_TASK_SUMMARY_DAILY)
                        : List.of(AI_VIDEO_BATCH, AI_VIDEO_SUPPLIER, AI_VIDEO_SPU, AI_TASK_SUMMARY_DAILY);
                case AiTaskFinishEvent.SCENE_IMAGE_WHITE_BG, AiTaskFinishEvent.SCENE_IMAGE_DESIGN ->
                        List.of(AI_TASK_SUMMARY_DAILY);
                default -> List.of();
            };
        }
    }
}
