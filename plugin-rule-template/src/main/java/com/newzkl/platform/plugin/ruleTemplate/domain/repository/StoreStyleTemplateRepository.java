package com.newzkl.platform.plugin.ruleTemplate.domain.repository;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;

import com.newzkl.platform.plugin.ruleTemplate.model.entity.StoreStyleTemplateDTO;
import com.newzkl.platform.plugin.ruleTemplate.model.query.StoreStyleTemplateQuery;
import com.newzkl.platform.plugin.ruleTemplate.model.res.StoreStyleTemplateRes;

import java.util.List;

/**
 * 门店样式模板持久化端口
 *
 * <p>管理普通模板、样板店快照及使用计数
 */
public interface StoreStyleTemplateRepository {

    /**
     * 新增或更新样式模板
     *
     * @param template 待持久化的模板，已有主键时执行更新
     * @return 持久化后的模板
     */
    StoreStyleTemplateDTO save(StoreStyleTemplateDTO template);

    /**
     * 新增或更新样式模板
     *
     * @param templateList 待持久化的模板，已有主键时执行更新
     * @return 持久化后的模板
     */
    void batchSave(List<StoreStyleTemplateDTO> templateList);

    /**
     * 按条件分页查询普通模板或样板店快照
     *
     * <p>主数据为模板；账号可见性条件由调用方传入</p>
     *
     * @param query 模板类型、状态、创建人及分页条件
     * @return 模板分页
     */
    Page<StoreStyleTemplateRes> page(StoreStyleTemplateQuery query);

    /**
     * 按筛选条件读取单个模板
     *
     * <p>主数据为模板；不额外装配样式列表</p>
     *
     * @param query 模板筛选条件
     * @return 匹配的模板，不存在时为 null
     */
    StoreStyleTemplateDTO detail(StoreStyleTemplateQuery query);

    /**
     * 按主键读取模板详情
     *
     * <p>主数据为模板；不额外装配样式列表</p>
     *
     * @param id 模板主键
     * @return 模板详情，不存在时为 null
     */
    StoreStyleTemplateDTO detail(Long id);

    /**
     * 按主键删除模板
     *
     * @param id 待删除的模板主键
     */
    void delete(Long id);

    /**
     * 累加模板的门店数与使用门店数
     *
     * @param id 模板主键；为空时不更新
     * @param storeDelta 门店数增量，可为负数
     * @param useStoreDelta 使用门店数增量，可为负数
     */
    void incrementNum(Long id, int storeDelta, int useStoreDelta);
}
