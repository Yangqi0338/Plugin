package com.newzkl.platform.plugin.ruleTemplate.model.entity;

import lombok.Data;

import java.io.Serializable;

/**
 * 样式应用级卡片上下文
 *
 * <p>一张卡片的稳定业务身份: 应用市场活动应用ID + 铺货 SPU 行 ID;
 * 同一商品被多个应用选中时按多条记录并存, 供 C 端按应用上下文查询商品卡</p>
 *
 * @author noah
 */
@Data
public class StyleActivityGoodsDTO implements Serializable {

    private static final long serialVersionUID = 1L;

    /**
     * 应用ID
     * @ext 应用市场应用活动主键, 值域由应用市场插件解释
     */
    private Long appId;

    /**
     * 铺货 SPU 行 ID
     * @ext store_goods 主键
     */
    private Long goodsId;
}
