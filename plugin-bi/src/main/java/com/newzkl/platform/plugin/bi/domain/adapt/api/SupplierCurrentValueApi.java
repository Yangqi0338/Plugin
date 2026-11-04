package com.newzkl.platform.plugin.bi.domain.adapt.api;

import com.newzkl.platform.plugin.bi.model.dto.SupplierCurrentValueInfo;
import com.newzkl.platform.plugin.bi.model.dto.SupplierTodoCountInfo;

/**
 * 供应商当前值出站端口
 *
 * <p>待办、保证金、席位、在架 SKU 等"此刻存量"指标直查业务事实, 不进宽表</p>
 */
public interface SupplierCurrentValueApi {

    /**
     * 待办当前值
     *
     * @param supplierId 供应商账号
     * @return 待办计数, 账号为空返回全 0
     */
    SupplierTodoCountInfo todo(Long supplierId);

    /**
     * 经营数据当前值卡片
     *
     * @param supplierId 供应商账号
     * @return 当前值, 账号为空返回全 0
     */
    SupplierCurrentValueInfo current(Long supplierId);
}
