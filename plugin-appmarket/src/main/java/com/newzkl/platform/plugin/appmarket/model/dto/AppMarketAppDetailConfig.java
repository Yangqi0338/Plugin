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
 * <p>结算与售后公共段 + 应用级奖励类型/权益 + 奖励作用域; 商品集合只存在于 rewardScopes 中;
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
     * 奖励类型
     * @ext 活动非空; 模板固定为 COMMISSION
     */
    private List<AppMarketEnum.RewardType> rewardTypes;

    /**
     * 权益配置
     * @ext 仅活动使用, 参与即给, 不含门槛
     */
    private AppMarketRightsConfig rights;

    /**
     * 奖励作用域
     * @ext 只含分佣与商品范围, 不含权益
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
