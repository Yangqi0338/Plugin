package com.newzkl.platform.plugin.appmarket.model.query;

import lombok.Data;

/**
 * 应用市场门店分页查询
 *
 * <p>供应用配置选择门店, 名称模糊匹配</p>
 *
 * @author noah
 */
@Data
public class AppMarketStorePageQuery {

    /**
     * 门店名称
     * @ext 可空, 模糊匹配; 为空返回全部门店
     */
    private String name;

    /**
     * 当前页
     */
    private Integer pageNo = 1;

    /**
     * 每页数量
     */
    private Integer pageSize = 10;
}
