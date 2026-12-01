package com.newzkl.platform.plugin.activity.domain.adapt.repository;

import com.newzkl.platform.plugin.activity.model.dto.CciActivityGoodsDTO;
import com.newzkl.platform.base.common.core.model.enums.CommonEnum;
import com.newzkl.platform.base.common.ddd.model.enums.market.CciActivityEnum;

import java.util.List;

/**
 * CCI 分销活动商品仓储
 *
 * @author noah
 */
public interface CciActivityGoodsRepository {

    /**
     * 查活动有效商品
     *
     * <p>有效口径 = state 有效且未失效 (valid_flag 正常); 下单校验商品是否在活动内、缓存商品 ID 集回填用</p>
     *
     * @param activityId 活动ID
     * @return 有效商品列表, 无则空列表
     */
    List<CciActivityGoodsDTO> listValidByActivityId(Long activityId);

    /**
     * 按铺货 SPU 行 ID 集查有效商品
     *
     * <p>有效口径 = state 有效且未失效 (valid_flag 正常); C 端活动专区按 goodsId 集批量取数用</p>
     *
     * @param goodsIds 铺货 SPU 行 ID (store_goods 主键) 集
     * @return 有效商品列表, 无则空列表
     */
    List<CciActivityGoodsDTO> listValidByGoodsIds(List<Long> goodsIds);

    /**
     * 批量新建活动商品
     *
     * @param list 活动商品列表 (activityId 必带)
     * @return 插入行数
     */
    int batchCreate(List<CciActivityGoodsDTO> list);

    /**
     * 删除活动全部商品行
     *
     * <p>活动编辑整体替换用, 逻辑删</p>
     *
     * @param activityId 活动ID
     * @return 删除行数
     */
    int deleteByActivityId(Long activityId);

    /**
     * 统计活动有效商品数
     *
     * <p>有效口径 = state 有效且未失效 (valid_flag 正常)</p>
     *
     * @param activityId 活动ID
     * @return 有效商品行数
     */
    long countValidByActivityId(Long activityId);

    /**
     * 查 SPU 集在其他活动下的有效商品行
     *
     * <p>活动保存商品唯一性校验用; 有效口径 = state 有效, valid_flag 失效行仍占用活动名额一并返回</p>
     *
     * @param spuIds            SPU ID 集
     * @param excludeActivityId 排除的活动ID (编辑当前活动时传自身), 可空
     * @return 冲突商品行列表, 无则空列表
     */
    List<CciActivityGoodsDTO> listValidBySpuIdsExcludeActivity(List<Long> spuIds, Long excludeActivityId);

    /**
     * 查 SPU 集关联的活动 ID 集
     *
     * <p>商品上下架联动失效标记的影响面记录用</p>
     *
     * @param spuIds SPU ID 集
     * @return 去重活动 ID 集, 无则空列表
     */
    List<Long> listActivityIdsBySpuIds(List<Long> spuIds);

    /**
     * 按 SPU 集批量更新失效标记
     *
     * <p>商品上下架联动入口, 覆盖写幂等, 不区分行 state (人工移除与本标记解耦)</p>
     *
     * @param spuIds SPU ID 集
     * @param flag 目标失效标记
     * @return 更新行数
     */
    int updateValidFlagBySpuIds(List<Long> spuIds, CciActivityEnum.GoodsFlag flag);
}
