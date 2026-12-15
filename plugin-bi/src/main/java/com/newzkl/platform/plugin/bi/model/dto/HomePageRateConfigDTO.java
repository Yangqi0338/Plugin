package com.newzkl.platform.plugin.bi.model.dto;

import lombok.Builder;
import lombok.Data;

import java.io.Serializable;
import java.math.BigDecimal;

/**
 * 知链数据确认率配置 DTO
 *
 * <p>近30日存证确认率演示配置: 区间随机取值, 今日值缓存至 0 点过期后懒计算重新随机,
 * 不叠加真实核验通过率</p>
 */
@Data
@Builder
public class HomePageRateConfigDTO implements Serializable {

    /**
     * 区间下限(百分数, 两位小数)
     */
    private BigDecimal minRate;

    /**
     * 区间上限(百分数, 两位小数)
     */
    private BigDecimal maxRate;
}
