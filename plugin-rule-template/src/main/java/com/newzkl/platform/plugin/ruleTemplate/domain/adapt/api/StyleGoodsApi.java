package com.newzkl.platform.plugin.ruleTemplate.domain.adapt.api;

import java.util.List;

/**
 * 样式商品出站端口，仅提供样板商品选品复制与模板发布上架两个动作
 */
public interface StyleGoodsApi {
    /**
     * 获取渠道选品互斥锁，并持有至当前事务完成
     *
     * @param channelId 执行选品的渠道主键；调用须处于有效事务内
     */
    void syncStoreGoods(Long sourceChannelId, Long channelId, List<Long> goodsIds);

    /**
     * 将样板店渠道的指定商品复制至目标渠道
     *
     * @param sourceChannelId 样板店来源渠道主键
     * @param channelId 接收商品的目标渠道主键
     * @param goodsIds 待复制的商品主键列表
     * @return 实际复制的商品数量
     */
    /**
     * 将模板商品上架到当前渠道；商品位扣减由门店商品域统一完成。
     *
     * @param channelId 当前渠道账号
     * @param goodsIds 模板内全部商品 ID
     */
    void shelfGoods(Long channelId, List<Long> goodsIds);
}
