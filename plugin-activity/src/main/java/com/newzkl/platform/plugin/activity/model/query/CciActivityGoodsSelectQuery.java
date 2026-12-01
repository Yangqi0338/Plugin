package com.newzkl.platform.plugin.activity.model.query;

import com.newzkl.platform.base.common.ddd.model.query.PageQuery;
import lombok.Data;
import lombok.EqualsAndHashCode;

/**
 * MMT 后台选活动商品查询
 *
 * <p>装修配置选择商品弹窗, 数据源为全部进行中活动的有效商品, 商品信息走铺货侧</p>
 *
 * @author noah
 */
@Data
@EqualsAndHashCode(callSuper = true)
public class CciActivityGoodsSelectQuery extends PageQuery {

    /**
     * 商品名称 (模糊)
     */
    private String name;
}
