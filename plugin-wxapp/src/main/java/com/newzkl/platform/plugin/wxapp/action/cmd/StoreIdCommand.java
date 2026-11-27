package com.newzkl.platform.plugin.wxapp.action.cmd;

import io.soabase.recordbuilder.core.RecordBuilder;

/**
 * 小程序门店ID命令
 *
 * @param storeId 门店ID
 */
@RecordBuilder
public record StoreIdCommand(Long storeId) {
}
