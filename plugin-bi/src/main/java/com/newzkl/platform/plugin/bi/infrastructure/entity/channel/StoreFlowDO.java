package com.newzkl.platform.plugin.bi.infrastructure.entity.channel;

import com.newzkl.platform.base.common.ddd.model.enums.account.AccountEnum;
import com.newzkl.platform.plugin.bi.model.annotation.BITableName;
import lombok.Data;
import lombok.EqualsAndHashCode;

/**
 * 门店流量宽表 (逻辑)
 *
 * <p>门店经营数据流统一增量事实表, 写入统一走 BiEventWriteDomain.write (eventId 幂等)</p>
 */
@EqualsAndHashCode(callSuper = true)
@Data
@BITableName(client = AccountEnum.Client.CHANNEL)
public class StoreFlowDO extends StoreFlowFieldsDO {
}
