package com.newzkl.platform.plugin.activity.model.query;

import com.newzkl.platform.base.common.core.model.enums.CommonEnum;
import com.newzkl.platform.base.common.ddd.model.query.PageQuery;
import jakarta.validation.constraints.NotNull;
import lombok.Data;
import lombok.EqualsAndHashCode;

/**
 * CCI 分销活动商品查询
 */
@Data
@EqualsAndHashCode(callSuper = true)
public class CciActivityGoodsQuery extends PageQuery {

    /**
     * 活动ID
     */
    @NotNull(message = "活动ID不能为空")
    private Long activityId;

    /**
     * 渠道商ID
     * @ext 精确匹配, 可空查全活动
     */
    private Long channelId;

    /**
     * SPU ID
     * @ext 精确匹配, 可空
     */
    private Long spuId;

    /**
     * 商品状态
     * @ext C 端固定传 YES, 管理端可空查全量
     */
    private CommonEnum.YesOrNo state;
}
