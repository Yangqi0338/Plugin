package com.newzkl.platform.plugin.bi.model.res.store;

import com.newzkl.platform.plugin.bi.model.enums.StoreDisplayTypeEnum;
import lombok.Data;

import java.io.Serializable;
import java.util.List;

/**
 * 门店展示配置出参
 *
 * <p>管理后台「门店数据累加配置」页全量配置: 26 项指标策略 + 累加节奏;
 * 展示数据值 = 真实值(选中门店聚合, null 按 0) + 演示值, 实时计算只读, 保存接口忽略</p>
 *
 * @author noah
 */
@Data
public class StoreDisplayConfigRes implements Serializable {

    /**
     * 指标策略列表 (枚举声明序即配置页展示序)
     */
    private List<ItemRes> strategies;

    /**
     * 累加节奏配置
     */
    private PaceRes pace;

    /**
     * 单个指标策略项
     */
    @Data
    public static class ItemRes implements Serializable {

        /**
         * 数据指标
         */
        private StoreDisplayTypeEnum typeCode;

        /**
         * 指标名称
         */
        private String typeName;

        /**
         * 启用状态
         *
         * @ext true 参与随机累加, false 仅展示不累加
         */
        private Boolean enabled;

        /**
         * 当前累计演示值
         */
        private Long demoValue;

        /**
         * 单次累加值
         */
        private Integer growthValue;

        /**
         * 展示数据值
         *
         * @ext 真实值(选中门店聚合, null 按 0) + 演示值, 只读实时计算, 保存接口忽略
         */
        private Long displayValue;
    }

    /**
     * 累加节奏配置
     */
    @Data
    public static class PaceRes implements Serializable {

        /**
         * 触发间隔秒数
         */
        private Integer intervalSeconds;

        /**
         * 每次随机累加的数据指标个数
         */
        private Integer randomCount;
    }
}
