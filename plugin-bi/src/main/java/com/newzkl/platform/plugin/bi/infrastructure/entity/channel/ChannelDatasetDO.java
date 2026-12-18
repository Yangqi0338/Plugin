package com.newzkl.platform.plugin.bi.infrastructure.entity.channel;

import com.newzkl.platform.base.common.ddd.model.enums.account.AccountEnum;
import com.newzkl.platform.plugin.bi.model.annotation.BITableName;
import lombok.Data;
import lombok.EqualsAndHashCode;

/**
 * 渠道商数据集宽表
 *
 * <p>数据资源中心 6 大数据集统计事实: 一行 = 一条存证计入一个数据集 (+1)。
 * 实时表 dws_realtime_channel_channel_dataset, 日表 dws_day_channel_channel_dataset</p>
 */
@EqualsAndHashCode(callSuper = true)
@Data
@BITableName(client = AccountEnum.Client.CHANNEL)
public class ChannelDatasetDO extends ChannelDatasetFieldsDO {
}
