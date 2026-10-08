package com.newzkl.platform.plugin.ruleTemplate.domain.repository;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;

import com.newzkl.platform.plugin.ruleTemplate.model.entity.ModelShopDTO;
import com.newzkl.platform.plugin.ruleTemplate.model.query.ModelShopQuery;
import com.newzkl.platform.plugin.ruleTemplate.model.res.ModelShopRes;

/**
 * @author niu
 * @description:
 * @date 2024/4/7 16:14
 */
public interface ModelShopRepository {

    /**
     * 新增样板店
     * @return
     */
    void save(ModelShopDTO modelShop);

    /**
     * 查询样板店分页
     * @param query
     * @return
     */
    Page<ModelShopRes> page(ModelShopQuery query);

    /**
     * 查询样板店
     */
    ModelShopDTO detail(ModelShopQuery query);

    /**
     * 查询样板店
     */
    ModelShopDTO detail(Long id);

    /**
     * 删除样板店
     */
    void delete(Long id);

    /**
     * 样板店计数增减
     *
     * @param id            样板店ID
     * @param storeDelta    门店数增量(可为负)
     * @param useStoreDelta 使用门店数增量(可为负)
     */
    void incrementNum(Long id, int storeDelta, int useStoreDelta);
}
