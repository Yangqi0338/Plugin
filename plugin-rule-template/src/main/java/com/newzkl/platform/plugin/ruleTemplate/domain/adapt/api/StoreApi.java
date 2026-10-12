package com.newzkl.platform.plugin.ruleTemplate.domain.adapt.api;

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
    StoreBinding storeById(Long storeId);

    /**
     * 按渠道查询对应门店的样式绑定信息
     *
     * <p>主数据为渠道对应门店的主键和已绑定样式编码</p>
     *
     * @param channelId 门店所属渠道主键
     * @return 门店及其样式绑定，不存在时为 null
     */
    StoreBinding storeByChannelId(Long channelId);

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
}
