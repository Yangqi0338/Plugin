package com.newzkl.platform.plugin.bi.domain.adapt.api;

import com.newzkl.platform.plugin.bi.model.dto.MmtHomeScope;

/**
 * MMT 当前小中台经营查询范围端口
 */
public interface MmtHomeScopeApi {

    /**
     * 解析当前小中台经营查询范围
     *
     * @return 查询范围; 无法确定时返回 null
     */
    MmtHomeScope currentScope();
}
