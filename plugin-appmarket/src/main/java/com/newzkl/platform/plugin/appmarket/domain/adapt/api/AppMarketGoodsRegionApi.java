package com.newzkl.platform.plugin.appmarket.domain.adapt.api;

import com.newzkl.platform.plugin.appmarket.model.enums.AppMarketEnum;

/**
 * 商品区间判断出站端口
 *
 * <p>区分订单商品的普通 / 授权区间; 门店商品授权类型字段由他人开发,
 * 过渡实现恒返回普通, 字段落地后仅替换本端口实现</p>
 *
 * @author noah
 */
public interface AppMarketGoodsRegionApi {

    /**
     * 判断铺货商品行的商品区间
     *
     * @param storeSpuId 铺货 SPU 行主键
     * @return 门店商品-普通 或 门店商品-授权, 不返回指定商品作用域
     */
    AppMarketEnum.RewardScopeType regionOf(Long storeSpuId);
}
