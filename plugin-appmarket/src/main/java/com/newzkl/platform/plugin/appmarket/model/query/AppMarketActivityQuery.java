package com.newzkl.platform.plugin.appmarket.model.query;

import com.newzkl.platform.base.common.ddd.model.query.BizPageQuery;
import com.newzkl.platform.plugin.appmarket.model.enums.AppMarketEnum;
import lombok.Data;
import lombok.EqualsAndHashCode;

/**
 * 应用活动查询
 *
 * @author noah
 */
@EqualsAndHashCode(callSuper = true)
@Data
public class AppMarketActivityQuery extends BizPageQuery {

    /**
     * 应用类型
     */
    private AppMarketEnum.AppType appType;

    /**
     * 活动名称 (模糊)
     */
    private String name;

    /**
     * 状态
     */
    private AppMarketEnum.Status status;
}
