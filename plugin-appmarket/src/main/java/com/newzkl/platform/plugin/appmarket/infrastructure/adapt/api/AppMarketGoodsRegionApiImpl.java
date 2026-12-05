package com.newzkl.platform.plugin.appmarket.infrastructure.adapt.api;

import com.newzkl.platform.plugin.appmarket.domain.adapt.api.AppMarketGoodsRegionApi;
import com.newzkl.platform.plugin.appmarket.model.enums.AppMarketEnum;
import org.springframework.stereotype.Service;

/**
 * 商品区间判断出站端口实现
 *
 * <p>过渡口径: 门店商品授权类型字段未落地, 全部按普通区间处理;
 * 字段落地后仅替换本实现, 结算与匹配链路不动</p>
 *
 * @author noah
 */
@Service("appMarketGoodsRegionApi")
public class AppMarketGoodsRegionApiImpl implements AppMarketGoodsRegionApi {

    /**
     * 判断铺货商品行的商品区间
     *
     * @param storeSpuId 铺货 SPU 行主键
     * @return 固定返回门店商品-普通
     */
    @Override
    public AppMarketEnum.RewardScopeType regionOf(Long storeSpuId) {
        // TODO 门店商品授权类型字段落地后按真实商品类型返回授权区间
        return AppMarketEnum.RewardScopeType.STORE_GOODS_NORMAL;
    }
}
