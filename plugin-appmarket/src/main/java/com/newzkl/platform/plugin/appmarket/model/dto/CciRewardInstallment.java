package com.newzkl.platform.plugin.appmarket.model.dto;

import com.fasterxml.jackson.annotation.JsonAnySetter;
import com.fasterxml.jackson.annotation.JsonIgnore;
import lombok.Data;

import java.math.BigDecimal;
import java.util.LinkedHashMap;
import java.util.Map;

/**
 * CCI 分笔发放规则项
 *
 * @author noah
 */
@Data
public class CciRewardInstallment {

    /**
     * 笔次
     * @ext 从 1 开始连续的正整数, 同一模板内不重复
     */
    private Integer seq;

    /**
     * 延迟天数
     * @ext 前一笔发放后 N 天, 第 1 笔固定为 0
     */
    private Integer delayDays;

    /**
     * 该笔发放比例
     * @ext 0-100 百分数, 最多两位小数
     */
    private BigDecimal ratio;

    /**
     * 未知配置字段
     */
    @JsonIgnore
    private Map<String, Object> unknownFields = new LinkedHashMap<>();

    /**
     * 收集未知配置字段
     *
     * @param key 字段名
     * @param value 字段值
     */
    @JsonAnySetter
    public void putUnknownField(String key, Object value) {
        unknownFields.put(key, value);
    }
}
