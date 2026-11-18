package com.newzkl.platform.plugin.fission.action.cmd;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;

/**
 * 供应链金融申请审核拒绝命令
 *
 * @param applyId 申请单主键
 * @param reason  拒绝原因
 * @author noah
 */
public record ScfApplyAuditRefuseCommand(
        @NotNull Long applyId,
        @NotBlank String reason) {
}
