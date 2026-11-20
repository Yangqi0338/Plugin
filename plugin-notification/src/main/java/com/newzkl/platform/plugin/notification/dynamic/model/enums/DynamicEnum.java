package com.newzkl.platform.plugin.notification.dynamic.model.enums;

import com.baomidou.mybatisplus.annotation.EnumValue;
import com.fasterxml.jackson.annotation.JsonValue;
import com.newzkl.platform.base.common.core.model.enums.IEnum;
import com.newzkl.platform.base.common.ddd.model.enums.blockchain.BlockchainEnum;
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
     * <p>编码分段: 1xx 上链场景(blockchain:on), 2xx 核验场景(blockchain:verify, 仅通过), 3xx AI 场景二期预留</p>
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
        // ===== 3xx AI 场景(二期预留, 本期不定义值)=====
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
        /** 文案模板, 占位符 {displayNo} {subject} {metric} 查询侧渲染 */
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
    }
}
