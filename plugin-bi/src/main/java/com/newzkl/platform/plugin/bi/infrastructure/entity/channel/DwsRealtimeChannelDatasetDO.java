package com.newzkl.platform.plugin.bi.infrastructure.entity.channel;

import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;
import lombok.EqualsAndHashCode;
import org.dromara.autotable.annotation.TableIndex;
import org.dromara.autotable.annotation.TableIndexes;

/** ChannelDataset实时宽表 */
@EqualsAndHashCode(callSuper = true)
@Data
@TableName("dws_realtime_channel_channel_dataset")
@TableIndexes(@TableIndex(name = "event_time_id", fields = {"eventTime", "id"}))
public class DwsRealtimeChannelDatasetDO extends ChannelDatasetFieldsDO {
}
