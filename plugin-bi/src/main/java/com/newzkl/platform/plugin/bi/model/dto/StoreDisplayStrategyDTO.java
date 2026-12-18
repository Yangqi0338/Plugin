package com.newzkl.platform.plugin.bi.model.dto;

import com.newzkl.platform.plugin.bi.model.enums.StoreDisplayTypeEnum;
import lombok.Builder;
import lombok.Data;

import java.io.Serializable;

/**
 * 门店展示配置指标策略 DTO
 *
 * <p>一行 = 一个数据指标的演示累加策略, demoValue 为运行态累计演示值(累加任务持续累加),
 * growthValue 为每次命中随机抽样后的单次增量; 配置为全局一套, 对所有选中门店生效</p>
 *
 * @author noah
 */
@Data
@Builder
public class StoreDisplayStrategyDTO implements Serializable {

    /**
     * 数据指标
     */
    private StoreDisplayTypeEnum typeCode;

    /**
     * 数据指标名称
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
     * 排序号
     *
     * @ext 默认取枚举 ordinal, 配置页展示顺序
     */
    private Integer sort;
}
