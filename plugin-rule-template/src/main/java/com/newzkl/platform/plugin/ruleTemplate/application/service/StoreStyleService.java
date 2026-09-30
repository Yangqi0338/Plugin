package com.newzkl.platform.plugin.ruleTemplate.application.service;

import com.newzkl.platform.plugin.ruleTemplate.model.entity.StoreStyleDTO;
import com.newzkl.platform.plugin.ruleTemplate.model.query.StoreStyleQuery;
import com.newzkl.platform.plugin.ruleTemplate.model.res.ModelShopStyleRes;
import com.newzkl.platform.plugin.ruleTemplate.model.res.StoreStyleRes;

import java.util.List;

/**
 * 门店样式应用服务
 *
 * @author KC
 */
public interface StoreStyleService {

    /**
     * 复制门店样式
     *
     * @param sourceStyleCode 源样式编码
     * @return 新样式编码
     */
    String copyStyle(String sourceStyleCode);

    /**
     * 删除门店样式
     *
     * @param styleCode 样式编码
     */
    void deleteStyle(String styleCode);

    /**
     * 使用门店样式
     *
     * @param styleCode 样式编码
     */
    void useStyle(String styleCode);

    /**
     * 设置默认门店样式（只有 Admin 和 Mmt_channel 能够调用）
     *
     * @param styleCode 样式编码
     */
    void setDefaultStyle(String styleCode);

    /**
     * 查询门店样式列表（包含样板店）
     *
     * @param query 查询条件
     * @return 样式列表
     */
    List<ModelShopStyleRes> queryStoreStyleList(StoreStyleQuery query);

    /**
     * 获取门店样式
     */
    StoreStyleDTO getModelShopStyle(Long accountId);
}