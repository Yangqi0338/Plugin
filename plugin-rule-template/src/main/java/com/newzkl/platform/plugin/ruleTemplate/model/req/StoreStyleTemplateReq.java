package com.newzkl.platform.plugin.ruleTemplate.model.req;

import com.newzkl.platform.base.common.ddd.model.enums.store.StoreStyleEnum;
import com.newzkl.platform.plugin.ruleTemplate.model.enums.StoreStyleTemplateEnum;
import com.newzkl.platform.base.common.ddd.model.req.BaseReq;
import lombok.Data;

/**
 * 门店样式模板创建或修改请求
 *
 * <p>modelShopId 为空时创建空白模板，否则从样板模板复制全部样式及选品</p>
 */
@Data
public class StoreStyleTemplateReq extends BaseReq {
    /**
     * 模板名称
     */
    private String modelShopName;
    /**
     * 模板描述
     */
    private String modelDescription;
    /**
     * 来源样板模板 ID
     */
    private Long modelShopId;
    /**
     * 模板状态
     */
    private StoreStyleTemplateEnum.State state;
}
