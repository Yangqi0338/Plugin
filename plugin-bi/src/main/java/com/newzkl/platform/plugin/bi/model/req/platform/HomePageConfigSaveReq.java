package com.newzkl.platform.plugin.bi.model.req.platform;

import com.newzkl.platform.plugin.bi.model.enums.HomePageTypeEnum;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import lombok.Data;

import java.io.Serializable;
import java.math.BigDecimal;
import java.util.List;

/**
 * 知链数据展示策略配置保存请求
 *
 * <p>整包保存: 三块触发节奏 + 块内策略项 + 确认率区间;
 * 演示数据值以提交值为新的当前值生效, 未提交的类型不受影响</p>
 */
@Data
public class HomePageConfigSaveReq implements Serializable {
    /**
     * 三块策略配置
     */
    @NotEmpty
    @Valid
    private List<BlockUpdate> blocks;

    /**
     * 确认率区间下限(百分数, 两位小数)
     *
     * @ext 与 maxRate 同时为空则不修改确认率配置
     */
    private BigDecimal minRate;

    /**
     * 确认率区间上限(百分数, 两位小数)
     */
    private BigDecimal maxRate;

    /**
     * 单块策略配置
     */
    @Data
    public static class BlockUpdate implements Serializable {

        /**
         * 策略块
         */
        @NotNull
        private HomePageTypeEnum.Block block;

        /**
         * 触发间隔秒数
         */
        @NotNull
        @Min(value = 1, message = "触发间隔秒数至少为 1")
        private Integer intervalSeconds;

        /**
         * 每次随机增长的数据类型个数
         */
        @NotNull
        @Min(value = 0, message = "随机增长个数不能为负数")
        private Integer randomCount;

        /**
         * 块内策略项列表
         */
        @NotEmpty
        @Valid
        private List<ItemUpdate> items;
    }

    /**
     * 单个策略项
     */
    @Data
    public static class ItemUpdate implements Serializable {

        /**
         * 数据类型
         */
        @NotNull
        private HomePageTypeEnum typeCode;

        /**
         * 启用状态
         */
        @NotNull
        private Boolean enabled;

        /**
         * 当前累计演示值(保存后作为新的当前值)
         */
        @NotNull
        @Min(value = 0, message = "演示数据值不能为负数")
        private Long demoValue;

        /**
         * 单次增长值
         */
        @NotNull
        @Min(value = 0, message = "增长数据值不能为负数")
        private Integer growthValue;
    }
}
