package com.newzkl.platform.plugin.bi.model.req.store;

import com.newzkl.platform.plugin.bi.model.enums.StoreDisplayTypeEnum;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import lombok.Data;

import java.io.Serializable;
import java.util.List;

/**
 * 门店展示配置整包保存请求
 *
 * <p>指标策略列表 + 累加节奏一次提交; 展示数据值为只读实时计算字段, 本请求不携带;
 * 数值合法性 (间隔≥1/随机个数≥1/增长值≥0) 由应用层校验抛业务异常</p>
 *
 * @author noah
 */
@Data
public class StoreDisplayConfigSaveReq implements Serializable {

    /**
     * 指标策略列表 (整包提交, 按指标编码逐行 upsert)
     */
    @NotEmpty
    @Valid
    private List<StrategyUpdate> strategies;

    /**
     * 累加节奏配置
     */
    @NotNull
    @Valid
    private PaceUpdate pace;

    /**
     * 单个指标策略
     */
    @Data
    public static class StrategyUpdate implements Serializable {

        /**
         * 数据指标
         */
        @NotNull
        private StoreDisplayTypeEnum typeCode;

        /**
         * 启用状态
         *
         * @ext true 参与随机累加, false 仅展示不累加
         */
        @NotNull
        private Boolean enabled;

        /**
         * 当前累计演示值 (保存后作为新的当前值)
         */
        @NotNull
        private Long demoValue;

        /**
         * 单次累加值 (≥0, 应用层校验)
         */
        @NotNull
        private Integer growthValue;
    }

    /**
     * 累加节奏配置
     */
    @Data
    public static class PaceUpdate implements Serializable {

        /**
         * 触发间隔秒数 (≥1, 应用层校验)
         */
        @NotNull
        private Integer intervalSeconds;

        /**
         * 每次随机累加的数据指标个数 (≥1, 应用层校验)
         */
        @NotNull
        private Integer randomCount;
    }
}
