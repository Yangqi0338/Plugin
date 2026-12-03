package com.newzkl.platform.plugin.appmarket.model.query;

import com.newzkl.platform.base.common.core.model.enums.CommonEnum;
import com.newzkl.platform.base.common.ddd.model.query.BizPageQuery;
import com.newzkl.platform.plugin.appmarket.model.enums.AppMarketEnum;
import lombok.Data;
import lombok.EqualsAndHashCode;

/**
 * 应用市场应用查询
 *
 * @author noah
 */
@EqualsAndHashCode(callSuper = true)
@Data
public class AppMarketAppQuery extends BizPageQuery {

    /**
     * 应用类型
     */
    private AppMarketEnum.AppType appType;

    /**
     * 应用名称 (模糊)
     */
    private String name;

    /**
     * 状态
     */
    private CommonEnum.YesOrNo status;
}
