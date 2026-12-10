package com.newzkl.platform.plugin.appmarket.model.dto;

import com.fasterxml.jackson.annotation.JsonAnySetter;
import com.fasterxml.jackson.annotation.JsonIgnore;
import com.newzkl.platform.plugin.appmarket.model.enums.AppMarketEnum;
import lombok.Data;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * 应用详细配置
 *
 * <p>结算、售后与门店范围公共段 + 奖励作用域; 商品集合、奖励类型与权益均在作用域内;
 * 应用说明在应用级字段; 门槛金额不在本期配置范围; 未知字段由领域服务统一拒绝</p>
 *
 * @author noah
 */
@Data
public class AppMarketAppDetailConfig {

    /**
     * 分佣结算时间
     */
    private AppMarketEnum.SettlementTime settlementTime;

    /**
     * 退款限制
     * @ext 售后限制编码列表, 最多 4 项; 空表示不额外限制
     */
    private List<AppMarketEnum.RefundRestriction> refundRestrictions;

    /**
     * 门店配置范围
     * @ext 可空, 保存时缺省归一为全部范围; 线下门店本期保存拒绝
     */
    private AppMarketEnum.StoreScopeType storeScopeType;

    /**
     * 指定门店集合
     * @ext 仅 SPECIFIED 使用; 非空, 去重保序; 全部范围为空列表
     */
    private List<Long> storeIds;

    /**
     * 奖励作用域
     * @ext 非空; 每项含奖励类型、权益、分佣规则与商品范围
     */
    private List<AppMarketRewardScopeConfig> rewardScopes;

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
