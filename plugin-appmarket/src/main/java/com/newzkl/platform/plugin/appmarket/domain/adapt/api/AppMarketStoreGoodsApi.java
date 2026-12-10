package com.newzkl.platform.plugin.appmarket.domain.adapt.api;

import com.newzkl.platform.base.common.ddd.facade.StoreGoodsDetailRpcVO;

import java.util.List;

/**
 * 铺货商品换算出站端口
 *
 * <p>订单商品携带铺货 SKU 行主键, 与应用商品集合的铺货 SPU 行主键口径不同,
 * 由本端口统一换码, 隔离具体查询来源</p>
 *
 * @author noah
 */
public interface AppMarketStoreGoodsApi {

    /**
     * 按铺货行主键批量查询订单校验用铺货行
     *
     * <p>不做上下架过滤, 一次查询供商品归属与门店归属两项校验共用</p>
     *
     * @param storeGoodsIds 铺货行主键列表 (SKU 行或 SPU 行)
     * @return 铺货行明细, 无有效行返回空列表
     */
    List<StoreGoodsDetailRpcVO> listOrderRowsByIds(List<Long> storeGoodsIds);

    /**
     * 按铺货 SPU 行主键批量查询铺货富化明细
     *
     * @param goodsIds 铺货 SPU 行主键列表
     * @return 铺货富化明细, 无有效行返回空列表
     */
    List<StoreGoodsDetailRpcVO> listDetailByGoodsIds(List<Long> goodsIds);
}
