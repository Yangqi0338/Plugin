package com.newzkl.platform.plugin.appmarket.model.dto;

import com.fasterxml.jackson.annotation.JsonAnySetter;
import com.fasterxml.jackson.annotation.JsonIgnore;
import com.newzkl.platform.plugin.appmarket.model.enums.AppMarketEnum;
import lombok.Data;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * 应用奖励作用域配置
 *
 * <p>商品范围 + 奖励类型 + 权益 + 分佣规则; 奖励类型与权益随作用域生效</p>
 *
 * @author noah
 */
@Data
public class AppMarketRewardScopeConfig {

    /**
     * 作用域类型
     */
    private AppMarketEnum.RewardScopeType scopeType;

    /**
     * 指定商品集合
     * @ext 仅 GOODS 使用; 去重保序; 持久化到商品关系表
     */
    private List<Long> storeGoodsIds;

    /**
     * 奖励类型
     * @ext 非空; 含 COMMISSION 时必须配置分佣规则, 含 RIGHT 时必须配置权益
     */
    private List<AppMarketEnum.RewardType> rewardTypes;

    /**
     * 权益配置
     * @ext 仅启用 RIGHT 时使用, 多选; 参与即给, 不含门槛
     */
    private List<AppMarketRightsConfig> rights;

    /**
     * 分佣发放规则
     * @ext 含 COMMISSION 时必填, 保存时生成规则快照
     */
    private AppMarketRewardRuleRef rewardRule;

    /**
     * 角色奖励
     * @ext 活动 7 个角色; 模板 3 个角色; 不含奖项名称
     */
    private List<AppMarketRoleReward> roleRewards;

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
