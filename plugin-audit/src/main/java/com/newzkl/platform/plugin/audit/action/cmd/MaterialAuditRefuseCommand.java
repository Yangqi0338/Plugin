package com.newzkl.platform.plugin.audit.action.cmd;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;

/**
 * 素材审核拒绝命令
 *
 * @param materialId 素材主键
 * @param reason 拒绝原因
 * @author KC
 */
public record MaterialAuditRefuseCommand(@NotNull Long materialId, @NotBlank String reason) {
}
