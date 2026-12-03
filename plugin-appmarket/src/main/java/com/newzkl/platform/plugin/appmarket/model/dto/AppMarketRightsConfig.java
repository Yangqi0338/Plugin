package com.newzkl.platform.plugin.appmarket.model.dto;

import com.fasterxml.jackson.annotation.JsonAnySetter;
import com.fasterxml.jackson.annotation.JsonIgnore;
import com.newzkl.platform.plugin.appmarket.model.enums.AppMarketEnum;
import lombok.Data;

import java.util.LinkedHashMap;
import java.util.Map;

/**
 * 权益配置
 *
 * <p>活动参与即给, 本期不含门槛金额</p>
 *
 * @author noah
 */
@Data
public class AppMarketRightsConfig {

    /**
     * 权益类型
     */
    private AppMarketEnum.RightsType rightType;

    /**
     * 未知配置字段
     */
    @JsonIgnore
    private Map<String, Object> unknownFields = new LinkedHashMap<>();

    /**
     * 收集未知配置字段
     *
     * @param key   字段名
     * @param value 字段值
     */
    @JsonAnySetter
    public void putUnknownField(String key, Object value) {
        unknownFields.put(key, value);
    }
}
