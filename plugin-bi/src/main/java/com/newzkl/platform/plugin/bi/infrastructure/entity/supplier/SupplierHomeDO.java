package com.newzkl.platform.plugin.bi.infrastructure.entity.supplier;

import com.newzkl.platform.base.common.ddd.model.enums.account.AccountEnum;
import com.newzkl.platform.plugin.bi.model.annotation.BITableName;
import lombok.Data;
import lombok.EqualsAndHashCode;

/**
 * 供应商 HOME 总览宽表
 */
@EqualsAndHashCode(callSuper = true)
@Data
@BITableName(client = AccountEnum.Client.SUPPLIER)
public class SupplierHomeDO extends SupplierHomeFieldsDO {
}
