package com.newzkl.platform.plugin.audit.action.cmd;

import jakarta.validation.constraints.NotNull;

/**
 * 素材审核通过命令
 *
 * @param materialId 素材主键
 * @author KC
 */
public record MaterialAuditPassCommand(@NotNull Long materialId) {
}
