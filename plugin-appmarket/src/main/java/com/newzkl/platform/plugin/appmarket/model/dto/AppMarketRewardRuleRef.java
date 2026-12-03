package com.newzkl.platform.plugin.appmarket.model.dto;

import com.fasterxml.jackson.annotation.JsonAnySetter;
import com.fasterxml.jackson.annotation.JsonIgnore;
import lombok.Data;

import java.util.LinkedHashMap;
import java.util.Map;

/**
 * 分佣发放规则引用
 *
 * <p>客户端只提交 templateId; snapshot 由服务端保存时按模板生成并覆盖</p>
 *
 * @author noah
 */
@Data
public class AppMarketRewardRuleRef {

    /**
     * 发放规则模板ID
     */
    private Long templateId;

    /**
     * 规则快照
     * @ext 服务端生成, 客户端提交值不生效
     */
    private AppMarketRewardRuleTemplateConfig snapshot;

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
