package com.newzkl.platform.plugin.appmarket.infrastructure.adapt.api;

import cn.hutool.core.collection.CollUtil;
import com.newzkl.platform.base.biz.store.facade.StoreGoodsFacade;
import com.newzkl.platform.base.biz.store.facade.model.StoreGoodsIdsRpcQuery;
import com.newzkl.platform.base.common.ddd.facade.StoreGoodsDetailRpcVO;
import com.newzkl.platform.base.common.ddd.infrastructure.rpc.RpcReference;
import com.newzkl.platform.base.common.ddd.model.enums.goods.StoreGoodsEnum;
import com.newzkl.platform.plugin.appmarket.domain.adapt.api.AppMarketStoreGoodsApi;
import org.springframework.stereotype.Service;

import java.util.List;

/**
 * 铺货商品换算出站端口实现
 *
 * @author noah
 */
@Service("appMarketStoreGoodsApi")
public class AppMarketStoreGoodsApiImpl implements AppMarketStoreGoodsApi {

    @RpcReference
    private StoreGoodsFacade storeGoodsFacade;

    /**
     * 按铺货行主键批量查询订单校验用铺货行
     *
     * <p>不做上下架过滤, 一次查询供商品归属与门店归属两项校验共用</p>
     *
     * @param storeGoodsIds 铺货行主键列表 (SKU 行或 SPU 行)
     * @return 铺货行明细, 无有效行返回空列表
     */
    @Override
    public List<StoreGoodsDetailRpcVO> listOrderRowsByIds(List<Long> storeGoodsIds) {
        if (CollUtil.isEmpty(storeGoodsIds)) {
            return List.of();
        }
        return storeGoodsFacade.listByIdList(StoreGoodsIdsRpcQuery.of(storeGoodsIds));
    }

    /**
     * 按铺货 SPU 行主键批量查询铺货富化明细
     *
     * <p>只保留上架铺货行 (state = LISTED): 下架或状态为空的行剔除, 选品与商品卡查询同口径</p>
     *
     * @param goodsIds 铺货 SPU 行主键列表
     * @return 上架铺货富化明细, 无有效行返回空列表
     */
    @Override
    public List<StoreGoodsDetailRpcVO> listDetailByGoodsIds(List<Long> goodsIds) {
        if (CollUtil.isEmpty(goodsIds)) {
            return List.of();
        }
        return storeGoodsFacade.listByIdList(StoreGoodsIdsRpcQuery.of(goodsIds)).stream()
                .filter(vo -> vo.getState() == StoreGoodsEnum.State.LISTED)
                .toList();
    }
}
