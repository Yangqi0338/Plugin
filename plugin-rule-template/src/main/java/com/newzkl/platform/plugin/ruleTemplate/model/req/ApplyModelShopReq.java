package com.newzkl.platform.plugin.ruleTemplate.model.req;

import jakarta.validation.constraints.NotNull;
import lombok.Data;

/**
 * 申请样板店请求
 *
 * @author niu
 */
@Data
public class ApplyModelShopReq {


    /**
     * 样板店名称
     */
    private String name;

    /**
     * 样板店描述
     */
    private String description;

    /**
     * 源样式模板ID
     */
    @NotNull
    private String templateCode;

}

