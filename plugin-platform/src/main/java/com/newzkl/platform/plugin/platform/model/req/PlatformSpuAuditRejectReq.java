package com.newzkl.platform.plugin.platform.model.req;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import lombok.Data;

/**
 * 平台 SPU 审核拒绝入参
 *
 * @author KC
 */
@Data
public class PlatformSpuAuditRejectReq {

    /**
     * SPU ID
     */
    @NotNull
    private Long spuId;

    /**
     * 拒绝原因
     */
    @NotBlank
    private String reason;
}
