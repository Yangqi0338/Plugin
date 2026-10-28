package com.newzkl.platform.plugin.bi.infrastructure.entity.admin;

import com.newzkl.platform.base.common.ddd.model.enums.account.AccountEnum;
import com.newzkl.platform.plugin.bi.model.annotation.BITableName;
import lombok.Data;
import lombok.EqualsAndHashCode;

/**
 * 存证链总览宽表(平台端)
 *
 * <p>字段 = 总览 KPI 计数, 事件落库时累加。
 * 实时表: dws_realtime_admin_blockchain_overview
 * 日表:   dws_day_admin_blockchain_overview</p>
 */
@EqualsAndHashCode(callSuper = true)
@Data
@BITableName(client = AccountEnum.Client.ADMIN)
public class BlockchainOverviewDO extends BlockchainOverviewFieldsDO {
}
