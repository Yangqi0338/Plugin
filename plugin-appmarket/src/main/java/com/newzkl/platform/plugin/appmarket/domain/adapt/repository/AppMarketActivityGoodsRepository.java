package com.newzkl.platform.plugin.appmarket.domain.adapt.repository;

import com.newzkl.platform.plugin.appmarket.model.dto.AppMarketActivityGoodsDTO;

import java.util.List;

/**
 * 应用活动商品关系仓储
 *
 * @author noah
 */
public interface AppMarketActivityGoodsRepository {

    /**
     * 查询活动商品ID集
     *
     * @param activityId 活动ID
     * @return 商品ID集, 按关系行创建顺序; 无则空列表
     */
    List<Long> listGoodsIdsByActivityId(Long activityId);

    /**
     * 批量查询活动商品关系
     *
     * @param activityIds 活动ID集
     * @return 商品关系列表, 按关系行创建顺序; 无则空列表
     */
    List<AppMarketActivityGoodsDTO> listByActivityIds(List<Long> activityIds);

    /**
     * 删除活动全部商品关系
     *
     * <p>活动编辑整体替换用, 逻辑删</p>
     *
     * @param activityId 活动ID
     * @return 删除行数
     */
    int deleteByActivityId(Long activityId);

    /**
     * 批量新建活动商品关系
     *
     * @param list 商品关系列表 (activityId 必带)
     * @return 插入行数
     */
    int batchSave(List<AppMarketActivityGoodsDTO> list);
}
