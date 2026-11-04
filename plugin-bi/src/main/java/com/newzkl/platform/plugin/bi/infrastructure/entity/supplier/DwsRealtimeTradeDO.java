package com.newzkl.platform.plugin.bi.infrastructure.entity.supplier;

import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;
import lombok.EqualsAndHashCode;
import org.dromara.autotable.annotation.TableIndex;
import org.dromara.autotable.annotation.TableIndexes;

/** Trade实时宽表 */
@EqualsAndHashCode(callSuper = true)
@Data
@TableName("dws_realtime_supplier_trade")
@TableIndexes({
        @TableIndex(name = "event_time_id", fields = {"eventTime", "id"}),
        @TableIndex(name = "user_stat_date", fields = {"userId", "statDate"})
})
public class DwsRealtimeTradeDO extends TradeFieldsDO {
}
