package com.newzkl.platform.plugin.appmarket.model.query;

import com.newzkl.platform.base.common.ddd.model.query.BizPageQuery;
import com.newzkl.platform.plugin.appmarket.model.enums.AppMarketEnum;
import lombok.Data;
import lombok.EqualsAndHashCode;

/**
 * 应用市场装修选品查询
 *
 * <p>按启用且已生效的应用聚合商品, 三个筛选条件均为可选且按 AND 组合</p>
 *
 * @author noah
 */
@EqualsAndHashCode(callSuper = true)
@Data
public class AppMarketGoodsSelectQuery extends BizPageQuery {

    /**
     * 应用类型
     * @ext 可空, 空不过滤
     */
    private AppMarketEnum.AppType appType;

    /**
     * 应用ID
     * @ext 可空, 空不过滤
     */
    private Long appId;

    /**
     * 商品名称
     * @ext 可空, 空不过滤; 按 SPU 名称模糊匹配
     */
    private String name;
}
