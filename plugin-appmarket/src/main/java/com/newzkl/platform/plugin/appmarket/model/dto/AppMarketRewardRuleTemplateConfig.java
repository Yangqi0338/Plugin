package com.newzkl.platform.plugin.appmarket.model.dto;

import com.fasterxml.jackson.annotation.JsonAnySetter;
import com.fasterxml.jackson.annotation.JsonIgnore;
import lombok.Data;

import java.math.BigDecimal;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * 奖励发放规则模板配置
 *
 * <p>金豆比例固定单笔 100%, 客户端无需提交, 服务端保存时默认写入;
 * CCI 分笔规则由客户端维护</p>
 *
 * @author noah
 */
@Data
public class AppMarketRewardRuleTemplateConfig {

    /**
     * 金豆发放比例
     * @ext 固定单笔 100%, 客户端可不传, 服务端保存时默认写入
     */
    private BigDecimal jindouRatio;

    /**
     * CCI 分笔规则列表
     * @ext 非空, 按 seq 从 1 连续编号, 比例之和为 100
     */
    private List<CciRewardInstallment> cciRules;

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
