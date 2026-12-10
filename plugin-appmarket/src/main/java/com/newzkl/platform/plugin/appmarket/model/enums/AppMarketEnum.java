package com.newzkl.platform.plugin.appmarket.model.enums;

import com.baomidou.mybatisplus.annotation.EnumValue;
import com.fasterxml.jackson.annotation.JsonValue;
import com.newzkl.platform.base.common.core.model.enums.IEnum;
import lombok.AllArgsConstructor;
import lombok.Getter;

/**
 * 应用市场相关枚举
 *
 * <p>应用类型决定基础配置归属, 状态只做启用/停用</p>
 *
 * @author noah
 */
public class AppMarketEnum {

    /**
     * 应用类型
     */
    @Getter
    @AllArgsConstructor
    public enum AppType implements IEnum<Integer> {
        /** 合伙人报单 */
        PARTNER_ORDER(1, "合伙人报单"),
        /** 线上店主 */
        ONLINE_STORE_OWNER(2, "线上店主"),
        /** 店铺分佣模板 */
        STORE_COMMISSION_TEMPLATE(3, "店铺分佣模板"),
        ;
        @EnumValue
        @JsonValue
        private final Integer code;
        private final String value;

        /**
         * 按 code 查找应用类型
         *
         * @param code 枚举编码, 可空
         * @return 匹配的应用类型, 未匹配返回 null
         */
        public static AppType of(Integer code) {
            if (code == null) {
                return null;
            }
            for (AppType type : values()) {
                if (type.getCode().equals(code)) {
                    return type;
                }
            }
            return null;
        }
    }

    /**
     * 奖励类型
     */
    @Getter
    @AllArgsConstructor
    public enum RewardType implements IEnum<Integer> {
        /** 分佣奖励 */
        COMMISSION(1, "分佣奖励"),
        /** 权益奖励 */
        RIGHT(2, "权益奖励"),
        ;
        @EnumValue
        @JsonValue
        private final Integer code;
        private final String value;

        /**
         * 按 code 查找奖励类型
         *
         * @param code 枚举编码, 可空
         * @return 匹配的奖励类型, 未匹配返回 null
         */
        public static RewardType of(Integer code) {
            if (code == null) {
                return null;
            }
            for (RewardType type : values()) {
                if (type.getCode().equals(code)) {
                    return type;
                }
            }
            return null;
        }
    }

    /**
     * 奖励作用域类型
     */
    @Getter
    @AllArgsConstructor
    public enum RewardScopeType implements IEnum<Integer> {
        /** 指定商品作用域 */
        GOODS(1, "指定商品"),
        /** 门店所有商品作用域, 门店全部铺货商品, 不区分普通/授权 */
        STORE_GOODS_NORMAL(2, "门店所有商品"),
        ;
        @EnumValue
        @JsonValue
        private final Integer code;
        private final String value;

        /**
         * 按 code 查找作用域类型
         *
         * @param code 枚举编码, 可空
         * @return 匹配的作用域类型, 未匹配返回 null
         */
        public static RewardScopeType of(Integer code) {
            if (code == null) {
                return null;
            }
            for (RewardScopeType type : values()) {
                if (type.getCode().equals(code)) {
                    return type;
                }
            }
            return null;
        }
    }

    /**
     * 门店配置范围
     *
     * <p>限定应用覆盖的下单门店, 线下门店为预留形态本期不开放</p>
     */
    @Getter
    @AllArgsConstructor
    public enum StoreScopeType implements IEnum<Integer> {
        /** 全部范围 */
        ALL(1, "全部范围"),
        /** 指定门店 */
        SPECIFIED(2, "指定门店"),
        /** 线下门店, 预留 */
        OFFLINE(3, "线下门店"),
        ;
        @EnumValue
        @JsonValue
        private final Integer code;
        private final String value;

        /**
         * 按 code 查找门店范围
         *
         * @param code 枚举编码, 可空
         * @return 匹配的门店范围, 未匹配返回 null
         */
        public static StoreScopeType of(Integer code) {
            if (code == null) {
                return null;
            }
            for (StoreScopeType type : values()) {
                if (type.getCode().equals(code)) {
                    return type;
                }
            }
            return null;
        }
    }

    /**
     * 权益类型
     */
    @Getter
    @AllArgsConstructor
    public enum RightsType implements IEnum<Integer> {
        /** 数字门店权限 */
        DIGITAL_STORE_PERMISSION(1, "数字门店权限"),
        /** 合伙人身份 */
        PARTNER_IDENTITY(2, "合伙人身份"),
        ;
        @EnumValue
        @JsonValue
        private final Integer code;
        private final String value;

        /**
         * 按 code 查找权益类型
         *
         * @param code 枚举编码, 可空
         * @return 匹配的权益类型, 未匹配返回 null
         */
        public static RightsType of(Integer code) {
            if (code == null) {
                return null;
            }
            for (RightsType type : values()) {
                if (type.getCode().equals(code)) {
                    return type;
                }
            }
            return null;
        }
    }

    /**
     * 分红条件
     *
     * <p>参与月度分红的资格身份, 在应用类型基础配置中二选一</p>
     */
    @Getter
    @AllArgsConstructor
    public enum DividendCondition implements IEnum<Integer> {
        /** 合伙人 */
        PARTNER(1, "合伙人"),
        /** 店主（拥有数字门店） */
        STORE_OWNER(2, "店主（拥有数字门店）"),
        ;
        @EnumValue
        @JsonValue
        private final Integer code;
        private final String value;

        /**
         * 映射分红条件到权益类型
         *
         * <p>分红参与人认定与权益发放共用同一映射, 收敛此处避免口径分叉</p>
         *
         * @return 对应权益类型
         */
        public RightsType toRightsType() {
            return this == PARTNER ? RightsType.PARTNER_IDENTITY : RightsType.DIGITAL_STORE_PERMISSION;
        }
    }

    /**
     * 应用订单结算状态
     *
     * <p>权益发放不推进该状态, 由后续分佣结算切片推进</p>
     */
    @Getter
    @AllArgsConstructor
    public enum AppOrderStatus implements IEnum<Integer> {
        /** 待结算 */
        PENDING_SETTLE(1, "待结算"),
        /** 已结算 */
        SETTLED(2, "已结算"),
        ;
        @EnumValue
        @JsonValue
        private final Integer code;
        private final String value;
    }

    /**
     * 权益获得来源方式
     *
     * <p>当前仅应用权益发放一种来源, 其他来源后续切片再扩</p>
     */
    @Getter
    @AllArgsConstructor
    public enum GrantSource implements IEnum<Integer> {
        /** 应用权益发放 */
        APP_RIGHTS(1, "应用权益发放"),
        ;
        @EnumValue
        @JsonValue
        private final Integer code;
        private final String value;
    }

    /**
     * 分佣结算时间
     */
    @Getter
    @AllArgsConstructor
    public enum SettlementTime implements IEnum<Integer> {
        /** 订单支付完成 */
        PAYMENT_COMPLETED(1, "订单支付完成"),
        /** 已收货 */
        RECEIVED(2, "已收货"),
        /** 交易完成 */
        TRADE_COMPLETED(3, "交易完成"),
        /** 已结算 */
        SETTLED(4, "已结算"),
        ;
        @EnumValue
        @JsonValue
        private final Integer code;
        private final String value;

        /**
         * 按 code 查找结算时间
         *
         * @param code 枚举编码, 可空
         * @return 匹配的结算时间, 未匹配返回 null
         */
        public static SettlementTime of(Integer code) {
            if (code == null) {
                return null;
            }
            for (SettlementTime type : values()) {
                if (type.getCode().equals(code)) {
                    return type;
                }
            }
            return null;
        }
    }

    /**
     * 发放奖励类型
     *
     * <p>与分佣/权益的奖励类型不同, 按受益人实际到账形态区分</p>
     */
    @Getter
    @AllArgsConstructor
    public enum RewardKind implements IEnum<Integer> {
        /** 金豆 */
        JINDOU(1, "金豆"),
        /** CCI 币 */
        CCI(2, "CCI"),
        ;
        @EnumValue
        @JsonValue
        private final Integer code;
        private final String value;
    }

    /**
     * 发放计划状态
     */
    @Getter
    @AllArgsConstructor
    public enum PlanStatus implements IEnum<Integer> {
        /** 待发放 */
        PENDING_ISSUE(1, "待发放"),
        /** 已发放 */
        ISSUED(2, "已发放"),
        ;
        @EnumValue
        @JsonValue
        private final Integer code;
        private final String value;
    }

    /**
     * 售后限制编码
     *
     * <p>与一期 CciRefundFlags 的四项对齐: noCancel/noRefundOnly/noExchange/noReturnRefund;
     * 列表中出现某项表示该项售后被禁用, 空列表表示不额外限制</p>
     */
    @Getter
    @AllArgsConstructor
    public enum RefundRestriction implements IEnum<Integer> {
        /** 支付完成后不支持取消订单 */
        NO_CANCEL(0, "支付完成后不支持取消订单"),
        /** 订单不支持发货仅退款 */
        NO_REFUND_ONLY(1, "订单不支持发货仅退款"),
        /** 订单不支持发起换货 */
        NO_EXCHANGE(2, "订单不支持发起换货"),
        /** 订单不支持发起退货退款 */
        NO_RETURN_REFUND(3, "订单不支持发起退货退款"),
        ;
        @EnumValue
        @JsonValue
        private final Integer code;
        private final String value;

        /**
         * 按 code 查找售后限制
         *
         * @param code 枚举编码, 可空
         * @return 匹配的售后限制, 未匹配返回 null
         */
        public static RefundRestriction of(Integer code) {
            if (code == null) {
                return null;
            }
            for (RefundRestriction type : values()) {
                if (type.getCode().equals(code)) {
                    return type;
                }
            }
            return null;
        }
    }

    /**
     * 业绩类型
     *
     * <p>按业绩归属口径区分, 行存在即代表写入时点具备店主资格</p>
     */
    @Getter
    @AllArgsConstructor
    public enum PerformanceType implements IEnum<Integer> {
        /** 个人业绩 */
        PERSONAL(1, "个人业绩"),
        /** 直推业绩 */
        DIRECT(2, "直推业绩"),
        ;
        @EnumValue
        @JsonValue
        private final Integer code;
        private final String value;
    }

    /**
     * 业绩来源
     */
    @Getter
    @AllArgsConstructor
    public enum PerformanceSource implements IEnum<Integer> {
        /** 订单支付 */
        ORDER_PAYMENT(1, "订单支付"),
        /** 退款冲正 (预留, 本期不写) */
        REFUND_REVERSAL(2, "退款冲正"),
        ;
        @EnumValue
        @JsonValue
        private final Integer code;
        private final String value;
    }

    /**
     * 分红账单状态
     */
    @Getter
    @AllArgsConstructor
    public enum DividendBillState implements IEnum<Integer> {
        /** 预结算 */
        PRE_SETTLED(1, "预结算"),
        /** 已结算发放 */
        SETTLED(3, "已结算发放"),
        ;
        @EnumValue
        @JsonValue
        private final Integer code;
        private final String value;
    }
}
