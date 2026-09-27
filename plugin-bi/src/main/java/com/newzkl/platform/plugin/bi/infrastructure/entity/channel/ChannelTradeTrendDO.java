package com.newzkl.platform.plugin.bi.infrastructure.entity.channel;

import com.newzkl.platform.base.common.ddd.model.enums.account.AccountEnum;
import com.newzkl.platform.plugin.bi.model.annotation.BITableName;
import lombok.Data;
import lombok.EqualsAndHashCode;

/**
 * 渠道商交易走势宽表
 *
 * <p>支付成功事件记账(销售额/订单数), 按业务日期逐日一条; 查询侧按 trend_date 分组得本周/本月趋势</p>
 */
@EqualsAndHashCode(callSuper = true)
@Data
@BITableName(client = AccountEnum.Client.CHANNEL)
public class ChannelTradeTrendDO extends ChannelTradeTrendFieldsDO {
}
