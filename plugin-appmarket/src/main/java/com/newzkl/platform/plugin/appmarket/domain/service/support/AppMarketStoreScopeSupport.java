package com.newzkl.platform.plugin.appmarket.domain.service.support;

import cn.hutool.core.collection.CollUtil;
import com.newzkl.platform.plugin.appmarket.model.dto.AppMarketAppDetailConfig;
import com.newzkl.platform.plugin.appmarket.model.enums.AppMarketEnum;

/**
 * 应用门店范围判定
 *
 * <p>下单准入与支付匹配共用同一判定, 防止两处口径漂移</p>
 *
 * @author noah
 */
public final class AppMarketStoreScopeSupport {

    private AppMarketStoreScopeSupport() {
    }

    /**
     * 应用是否放行该门店
     *
     * <p>全部范围或未配置一律放行; 指定门店要求门店非空且在范围内</p>
     *
     * @param config 应用详细配置, 可空
     * @param storeId 订单门店ID, 可空
     * @return 放行返回 true
     */
    public static boolean allows(AppMarketAppDetailConfig config, Long storeId) {
        if (config == null || config.getStoreScopeType() != AppMarketEnum.StoreScopeType.SPECIFIED) {
            return true;
        }
        return storeId != null && CollUtil.contains(config.getStoreIds(), storeId);
    }
}
