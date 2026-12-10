package com.newzkl.platform.plugin.appmarket.domain.service.support;

import cn.hutool.core.collection.CollUtil;
import com.newzkl.platform.plugin.appmarket.model.dto.AppMarketRewardScopeConfig;
import com.newzkl.platform.plugin.appmarket.model.enums.AppMarketEnum;

import java.util.List;

/**
 * 应用订单奖励作用域解析
 *
 * <p>订单归属以支付时落库的作用域快照 (含奖励配置) 为准; 历史无快照订单按应用配置解析,
 * 配置了指定商品作用域时优先归属, 否则归门店所有商品作用域; 一个订单只归属一个作用域</p>
 *
 * @author noah
 */
public final class AppMarketScopeResolver {

    private AppMarketScopeResolver() {
    }

    /**
     * 按应用配置解析归属作用域 (指定商品优先)
     *
     * @param scopes 应用奖励作用域配置
     * @return 归属的作用域配置, 未配置可用作用域返回 null
     */
    public static AppMarketRewardScopeConfig resolveConfigScope(List<AppMarketRewardScopeConfig> scopes) {
        AppMarketRewardScopeConfig normalScope = null;
        for (AppMarketRewardScopeConfig scope : CollUtil.emptyIfNull(scopes)) {
            if (scope.getScopeType() == AppMarketEnum.RewardScopeType.GOODS) {
                return scope;
            }
            if (scope.getScopeType() == AppMarketEnum.RewardScopeType.STORE_GOODS_NORMAL) {
                normalScope = scope;
            }
        }
        return normalScope;
    }
}
