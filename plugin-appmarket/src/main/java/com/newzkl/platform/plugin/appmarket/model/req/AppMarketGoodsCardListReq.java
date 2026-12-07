package com.newzkl.platform.plugin.appmarket.model.req;

import com.newzkl.platform.plugin.appmarket.model.dto.AppMarketGoodsCardItemDTO;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotEmpty;
import lombok.Data;

import java.io.Serializable;
import java.util.List;

/**
 * C 端商品卡按应用上下文查询入参
 *
 * <p>页面保存的「应用 × 铺货行」卡片清单原样回传, 按首次出现顺序返回</p>
 *
 * @author noah
 */
@Data
public class AppMarketGoodsCardListReq implements Serializable {

    private static final long serialVersionUID = 1L;

    /**
     * 商品卡片查询项列表
     * @ext 非空; 重复的 (appId, goodsId) 只返回一行
     */
    @NotEmpty(message = "商品卡片列表不能为空")
    @Valid
    private List<AppMarketGoodsCardItemDTO> items;
}
