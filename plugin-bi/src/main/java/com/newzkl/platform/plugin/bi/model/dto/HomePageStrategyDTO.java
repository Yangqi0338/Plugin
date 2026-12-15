package com.newzkl.platform.plugin.bi.model.dto;

import com.newzkl.platform.plugin.bi.model.enums.HomePageTypeEnum;
import lombok.Builder;
import lombok.Data;

import java.io.Serializable;

/**
 * 知链数据展示策略项 DTO
 *
 * <p>一行 = 一个数据类型的演示增长策略, demoValue 为当前累计演示量(增长任务持续累加),
 * growthValue 为每次命中随机抽样后的单次增量</p>
 */
@Data
@Builder
public class HomePageStrategyDTO implements Serializable {

    /**
     * 数据类型
     */
    private HomePageTypeEnum typeCode;

    /**
     * 启用状态
     *
     * @ext true 参与随机增长, false 仅展示不增长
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
     * 排序号
     *
     * @ext 默认取枚举 ordinal, 配置页展示顺序
     */
    private Integer sort;
}
