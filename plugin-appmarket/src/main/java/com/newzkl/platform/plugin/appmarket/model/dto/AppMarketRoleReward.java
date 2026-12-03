package com.newzkl.platform.plugin.appmarket.model.dto;

import com.fasterxml.jackson.annotation.JsonAnySetter;
import com.fasterxml.jackson.annotation.JsonIgnore;
import com.newzkl.platform.base.common.ddd.model.enums.market.FissionEnum;
import lombok.Data;

import java.math.BigDecimal;
import java.util.LinkedHashMap;
import java.util.Map;

/**
 * 角色奖励配置
 *
 * <p>role 是业务键; 奖项名称从应用类型基础配置按 role 读取, 不在此配置</p>
 *
 * @author noah
 */
@Data
public class AppMarketRoleReward {

    /**
     * 角色
     */
    private FissionEnum.Role role;

    /**
     * 金豆奖励比例
     * @ext 百分数, 0-100
     */
    private BigDecimal jindouRatio;

    /**
     * CCI 奖励比例
     * @ext 百分数, 0-100
     */
    private BigDecimal cciRatio;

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
