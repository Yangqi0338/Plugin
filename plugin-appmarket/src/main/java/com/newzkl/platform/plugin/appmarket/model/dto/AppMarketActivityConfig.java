package com.newzkl.platform.plugin.appmarket.model.dto;

import com.fasterxml.jackson.annotation.JsonAnySetter;
import com.fasterxml.jackson.annotation.JsonIgnore;
import com.newzkl.platform.base.common.core.model.money.Money;
import lombok.Data;

import java.math.BigDecimal;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * 应用活动通用详细配置
 *
 * <p>全应用类型共用一套结构, 玩法未使用的字段可留空或配 0;
 * 未知字段在此收集, 由领域服务统一拒绝</p>
 *
 * @author noah
 */
@Data
public class AppMarketActivityConfig {

    /**
     * 活动商品集合
     * @ext storegoods 主键列表, 非空时去重保序; 持久化落活动商品关系表, 不存入 JSON 配置
     */
    private List<Long> storeGoodsIds;

    /**
     * CCI 比例
     * @ext 0-1 小数
     */
    private BigDecimal cciRatio;

    /**
     * 直推分佣比例
     * @ext 0-1 小数
     */
    private BigDecimal directCommissionRatio;

    /**
     * 门槛金额
     * @ext 不小于 0, DB JSON 存分
     */
    private Money thresholdAmount;

    /**
     * CCI 多级比例列表
     */
    private List<CciLevelRatio> cciRatioList;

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
