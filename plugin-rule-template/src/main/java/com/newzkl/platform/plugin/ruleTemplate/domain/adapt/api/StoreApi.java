package com.newzkl.platform.plugin.ruleTemplate.domain.adapt.api;

import com.newzkl.platform.base.biz.store.facade.model.StoreInfoRpcVO;

import java.util.List;

/**
 * 门店出站端口，查询门店归属并维护已发布样式编码
 */
public interface StoreApi {

    /**
     * 按门店主键读取样式绑定信息
     *
     * <p>主数据为门店主键和已绑定样式编码</p>
     *
     * @param storeId 门店主键
     * @return 门店及其样式绑定，不存在时为 null
     */
    StoreInfoRpcVO store(Long storeId);

    /**
     * 按渠道查询对应门店的样式绑定信息
     *
     * <p>主数据为渠道对应门店的主键和已绑定样式编码</p>
     *
     * @param channelId 门店所属渠道主键
     * @return 门店及其样式绑定，不存在时为 null
     */
    StoreInfoRpcVO storeByChannelId(Long channelId);

    /**
     * 查询账号的默认门店主键
     *
     * <p>主数据为默认门店主键</p>
     *
     * @param accountId 账号主键
     * @return 默认门店主键，无默认门店时为 null
     */
    Long defaultStoreId(Long accountId);

    /**
     * 更新门店绑定的已发布样式编码
     *
     * @param storeId 待更新的门店主键
     * @param styleCode 门店需绑定的样式编码
     */
    void updateStyleCode(Long storeId, String styleCode);

    /**
     * 按渠道与铺货记录ID批量解析商品SPU ID
     *
     * @param channelId 铺货记录所属渠道账号
     * @param goodsIds 铺货记录ID集合
     * @return SPU ID集合，入参为空返回空列表
     */
    List<Long> spuIdsByGoodsIds(Long channelId, List<Long> goodsIds);

    /**
     * 将样板店渠道的铺货记录复制到目标渠道，目标已有选品的商品不覆盖
     *
     * @param sourceChannelId 样板店所属渠道账号
     * @param channelId 目标渠道账号
     * @param spuIds 待复制的SPU ID集合
     */
    void syncStoreGoods(Long sourceChannelId, Long channelId, List<Long> spuIds);

    /**
     * 为目标渠道补齐样式内商品的选品，不受目标渠道选品范围限制
     *
     * @param channelId 目标渠道账号
     * @param spuIds 样式内全部SPU ID
     */
    void shelfGoods(Long channelId, List<Long> spuIds);
}
