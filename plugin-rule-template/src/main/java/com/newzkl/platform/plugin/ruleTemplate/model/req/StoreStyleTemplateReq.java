package com.newzkl.platform.plugin.ruleTemplate.model.req;

import com.newzkl.platform.base.common.core.model.check.UpdateCommand;
import com.newzkl.platform.base.common.ddd.model.enums.store.StoreStyleEnum;
import com.newzkl.platform.plugin.ruleTemplate.model.enums.StoreStyleTemplateEnum;
import com.newzkl.platform.base.common.ddd.model.req.BaseReq;
import jakarta.validation.constraints.NotNull;
import lombok.Data;

import java.io.Serializable;

/**
 * 门店样式模板创建或修改请求
 *
 * <p>modelShopCode 为空时创建空白模板，否则从样板模板复制全部样式及选品</p>
 */
@Data
public class StoreStyleTemplateReq implements Serializable {
    /**
     * 模板业务编码
     */
    @NotNull(groups = UpdateCommand.class)
    private String code;
    /**
     * 模板名称
     */
    private String name;
    /**
     * 模板描述
     */
    private String description;
    /**
     * 来源样板模板 ID
     */
    private String modelShopCode;
    /**
     * 导航配置 (前端生成的 JSON 字符串, 原样存储)
     */
    private String navConfig;
    /**
     * 模板状态
     */
    private StoreStyleTemplateEnum.State state;
}

