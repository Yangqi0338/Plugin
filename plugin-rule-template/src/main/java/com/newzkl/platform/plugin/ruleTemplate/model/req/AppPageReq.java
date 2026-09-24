package com.newzkl.platform.plugin.ruleTemplate.model.req;

import com.newzkl.platform.base.common.ddd.model.enums.store.StoreStyleEnum;
import com.newzkl.platform.base.common.ddd.model.req.BaseReq;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import lombok.Data;
import lombok.EqualsAndHashCode;

/**
 * 小程序页面路由增改入参
 *
 * @author KC
 */
@EqualsAndHashCode(callSuper = true)
@Data
public class AppPageReq extends BaseReq {

    /**
     * 页面名称
     */
    @NotBlank(message = "页面名称不能为空")
    @Size(max = 50, message = "页面名称长度不能超过50")
    private String name;

    /**
     * 前端路由
     */
    @NotBlank(message = "前端路由不能为空")
    private String frontRoute;

    /**
     * 后端路由
     */
    @NotBlank(message = "后端路由不能为空")
    private String backRoute;

    /**
     * 页面类型
     */
    @NotNull(message = "页面类型不能为空")
    private StoreStyleEnum.PageType pageType;
}
