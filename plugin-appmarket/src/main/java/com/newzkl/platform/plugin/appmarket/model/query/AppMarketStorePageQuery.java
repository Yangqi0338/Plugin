package com.newzkl.platform.plugin.appmarket.model.query;

import com.newzkl.platform.base.common.ddd.model.query.BizPageQuery;
import lombok.Data;
import lombok.EqualsAndHashCode;

/**
 * 应用市场门店分页查询
 *
 * <p>供应用配置选择门店, 名称模糊匹配; 分页参数继承统一分页基类</p>
 *
 * @author noah
 */
@EqualsAndHashCode(callSuper = true)
@Data
public class AppMarketStorePageQuery extends BizPageQuery {

    /**
     * 门店名称
     * @ext 可空, 模糊匹配; 为空返回全部门店
     */
    private String name;
}
