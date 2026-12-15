package com.newzkl.platform.plugin.bi.model.res.platform;

import com.newzkl.platform.plugin.bi.model.enums.HomePageTypeEnum;
import lombok.Data;

import java.io.Serializable;
import java.math.BigDecimal;
import java.util.List;

/**
 * 知链数据展示策略配置 Res
 *
 * <p>管理后台「知链数据展示策略配置」页全量配置: 三块触发节奏 + 各块数据类型策略项
 * (展示数值列 = 真实值 + 演示值实时计算) + 近30日存证确认率区间</p>
 */
@Data
public class HomePageConfigRes implements Serializable {

    /**
     * 三块策略配置(上部/下部/可信交换)
     */
    private List<BlockRes> blocks;

    /**
     * 近30日存证确认率配置
     */
    private RateRes rate;

    /**
     * 单块策略配置
     */
    @Data
    public static class BlockRes implements Serializable {

        /**
         * 策略块
         */
        private HomePageTypeEnum.Block block;

        /**
         * 触发间隔秒数
         */
        private Integer intervalSeconds;

        /**
         * 每次随机增长的数据类型个数
         */
        private Integer randomCount;

        /**
         * 块内策略项列表
         */
        private List<ItemRes> items;
    }

    /**
     * 单个策略项
     */
    @Data
    public static class ItemRes implements Serializable {

        /**
         * 数据类型
         */
        private HomePageTypeEnum typeCode;

        /**
         * 配置页展示名
         */
        private String label;

        /**
         * 启用状态
         */
        private Boolean enabled;

        /**
         * 当前累计演示值
         */
        private Long demoValue;

        /**
         * 单次增长值
         */
        private Integer growthValue;

        /**
         * 展示数值
         *
         * @ext 真实值(null 按 0) + 演示值, 实时计算只读
         */
        private Long displayValue;
    }

    /**
     * 确认率配置
     */
    @Data
    public static class RateRes implements Serializable {

        /**
         * 区间下限(百分数, 两位小数)
         */
        private BigDecimal minRate;

        /**
         * 区间上限(百分数, 两位小数)
         */
        private BigDecimal maxRate;

        /**
         * 今日取值
         */
        private BigDecimal todayRate;
    }
}
