package com.newzkl.platform.plugin.bi.infrastructure.entity.channel;

import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;
import lombok.EqualsAndHashCode;
import org.dromara.autotable.annotation.TableIndex;
import org.dromara.autotable.annotation.TableIndexes;

/** StoreFlow实时宽表 */
@EqualsAndHashCode(callSuper = true)
@Data
@TableName("dws_realtime_channel_store_flow")
@TableIndexes({
        @TableIndex(name = "event_time_id", fields = {"eventTime", "id"}),
        @TableIndex(name = "user_store_flow_time", fields = {"userId", "storeId", "flowType", "eventTime"})
})
public class DwsRealtimeStoreFlowDO extends StoreFlowFieldsDO {
}
