package com.newzkl.platform.plugin.ruleTemplate.model.req;

import com.newzkl.platform.base.common.ddd.model.enums.audit.AuditEnum;
import lombok.Data;

import jakarta.validation.constraints.NotNull;

/**
 * 审核样板店req
 *
 * @author niu
 */
@Data
public class AuditModelShopReq {

    /**
     * 样板店编码
     */
    @NotNull
    private String code;

    /**
     * 审核状态
     */
    private AuditEnum.State auditState;

    /**
     * 审核信息
     */
    private String auditInfo;

}

