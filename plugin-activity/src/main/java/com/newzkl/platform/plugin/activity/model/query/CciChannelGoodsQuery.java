package com.newzkl.platform.plugin.activity.model.query;

import com.newzkl.platform.base.common.ddd.model.enums.goods.StoreGoodsEnum;
import com.newzkl.platform.base.common.ddd.model.query.PageQuery;
import jakarta.validation.constraints.NotNull;
import lombok.Data;
import lombok.EqualsAndHashCode;

import java.util.List;

/**
 * CCI 分销活动选品查询 (渠道商已选品分页)
 *
 * @author noah
 */
@Data
@EqualsAndHashCode(callSuper = true)
public class CciChannelGoodsQuery extends PageQuery {

    /**
     * 活动ID
     * @ext 用于回填商品是否已在该活动, 非渠道商已选品筛选条件
     */
    @NotNull
    private Long activityId;

    /**
     * 渠道商账号ID
     */
    @NotNull
    private Long channelId;

    /**
     * 商品名称 (模糊)
     */
    private String name;

    /**
     * 上架状态筛选
     * @ext 空查全部; 仅 0 上架 / 1 下架
     */
    private StoreGoodsEnum.State state;

    /**
     * 平台商品分类ID
     */
    private Long categoryId;

    /**
     * SPU ID 集筛选
     */
    private List<Long> spuIdList;
}
