package com.newzkl.platform.plugin.appmarket.model.dto;

import lombok.Data;

import java.math.BigDecimal;

/**
 * CCI 多级比例配置项
 *
 * @author noah
 */
@Data
public class CciLevelRatio {

    /**
     * 等级
     * @ext 非负整数, 同一活动内不重复
     */
    private Integer level;

    /**
     * 比例
     * @ext 0-1 小数
     */
    private BigDecimal ratio;
}
