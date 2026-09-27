package com.newzkl.platform.plugin.bi.infrastructure.entity.partner;

import com.newzkl.platform.base.common.ddd.model.enums.account.AccountEnum;
import com.newzkl.platform.plugin.bi.model.annotation.BITableName;
import lombok.Data;
import lombok.EqualsAndHashCode;


/**
 * 服务商 HOME 总览宽表
 */
@EqualsAndHashCode(callSuper = true)
@Data
@BITableName(client = AccountEnum.Client.PARTNER)
public class PartnerHomeDO extends PartnerHomeFieldsDO {
}
