package com.newzkl.platform.plugin.appmarket.domain.adapt.repository;

import com.newzkl.platform.plugin.appmarket.model.dto.AppMarketAppGoodsDTO;

import java.util.List;

/**
 * 应用商品关系仓储
 *
 * @author noah
 */
public interface AppMarketAppGoodsRepository {

    /**
     * 查询应用全部商品关系
     *
     * @param appId 应用ID
     * @return 商品关系列表, 按关系行创建顺序; 无则空列表
     */
    List<AppMarketAppGoodsDTO> listByAppId(Long appId);

    /**
     * 批量查询应用商品关系
     *
     * @param appIds 应用ID集
     * @return 商品关系列表, 按关系行创建顺序; 无则空列表
     */
    List<AppMarketAppGoodsDTO> listByAppIds(List<Long> appIds);

    /**
     * 批量查询应用商品关系 (受限行数)
     *
     * <p>按关系行主键升序取前 limit 行, 供选品候选上限使用</p>
     *
     * @param appIds 应用ID集
     * @param limit 最大行数
     * @return 商品关系列表, 无则空列表
     */
    List<AppMarketAppGoodsDTO> listByAppIds(List<Long> appIds, int limit);

    /**
     * 删除应用全部商品关系
     *
     * <p>应用编辑整体替换用, 逻辑删</p>
     *
     * @param appId 应用ID
     * @return 删除行数
     */
    int deleteByAppId(Long appId);

    /**
     * 批量新建应用商品关系
     *
     * @param list 商品关系列表 (appId 必带)
     * @return 插入行数
     */
    int batchSave(List<AppMarketAppGoodsDTO> list);
}
