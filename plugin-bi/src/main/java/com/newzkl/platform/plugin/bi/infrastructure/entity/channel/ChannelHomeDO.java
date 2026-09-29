package com.newzkl.platform.plugin.bi.infrastructure.entity.channel;

import com.newzkl.platform.base.common.ddd.model.enums.account.AccountEnum;
import com.newzkl.platform.plugin.bi.model.annotation.BITableName;
import lombok.Data;
import lombok.EqualsAndHashCode;

/**
 * 渠道商 HOME 总览宽表
 *
 * <p>度量字段均为单值(事件落库时按增量/快照写入), 今/昨/累计由查询表域区分:
 * 实时表 = 今天, 日表按 biz_date = 昨天/历史累计</p>
 *
 * <p>实时表 dws_realtime_channel_home, 日表 dws_day_channel_home</p>
 */
@EqualsAndHashCode(callSuper = true)
@Data
@BITableName(client = AccountEnum.Client.CHANNEL)
public class ChannelHomeDO extends ChannelHomeFieldsDO {
}
