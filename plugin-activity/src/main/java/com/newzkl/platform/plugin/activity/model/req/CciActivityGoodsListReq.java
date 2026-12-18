package com.newzkl.platform.plugin.activity.model.req;

import jakarta.validation.constraints.NotEmpty;
import lombok.Data;

import java.io.Serializable;
import java.util.List;

/**
 * C 端活动商品按 ID 集查询入参
 *
 * <p>活动专区商品卡批量取数, 只按铺货 SPU 行 ID (goodsId) 定位</p>
 *
 * @author noah
 */
@Data
public class CciActivityGoodsListReq implements Serializable {

    private static final long serialVersionUID = 1L;

    /**
     * 铺货 SPU 行 ID 集合
     * @ext store_goods 主键集, 与活动商品落库的 goodsId 同源
     */
    @NotEmpty(message = "活动商品ID集合不能为空")
    private List<Long> goodsIds;
}
