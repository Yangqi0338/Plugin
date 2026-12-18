package com.newzkl.platform.plugin.openapi.platform.model;

import jakarta.validation.constraints.NotBlank;

/** 渠道取消未支付的采购单。 */
public record PlatformOrderCancelReq(@NotBlank String outOrderNo, String reason) {
}
