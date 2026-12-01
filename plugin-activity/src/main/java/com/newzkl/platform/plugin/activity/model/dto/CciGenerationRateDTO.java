package com.newzkl.platform.plugin.activity.model.dto;

import jakarta.validation.constraints.NotNull;
import lombok.Data;

import java.io.Serializable;
import java.math.BigDecimal;

/**
 * CCI 活动代际比例配置项
 *
 * <p>按代际承载 CCI 比例或分佣比例, 一代际一项; 未配置代际视为不发放</p>
 *
 * @author noah
 */
@Data
public class CciGenerationRateDTO implements Serializable {

    private static final long serialVersionUID = 1L;

    /**
     * 代际
     * @ext 0=购买人 (仅线上门店 CCI), 1=直接上级, 2-4=间接上级
     */
    @NotNull(message = "代际不能为空")
    private Integer generation;

    /**
     * 比例
     * @ext 百分比, 取值 0-100
     */
    @NotNull(message = "比例不能为空")
    private BigDecimal rate;
}
