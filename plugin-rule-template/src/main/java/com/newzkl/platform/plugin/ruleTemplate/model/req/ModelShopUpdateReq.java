package com.newzkl.platform.plugin.ruleTemplate.model.req;

import com.newzkl.platform.base.common.core.model.enums.CommonEnum;
import lombok.Data;

import jakarta.validation.constraints.NotEmpty;

/**
 * 修改样板店req
 */
@Data
public class ModelShopUpdateReq {

    /**
     * 样板Code
     */
    @NotEmpty(message = "样板Code不能为空")
    private String styleCode;

    /**
     * 状态
     */
    private CommonEnum.YesOrNo state;
}
