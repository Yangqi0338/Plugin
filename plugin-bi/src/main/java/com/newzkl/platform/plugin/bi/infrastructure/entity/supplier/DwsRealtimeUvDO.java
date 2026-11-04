package com.newzkl.platform.plugin.bi.infrastructure.entity.supplier;

import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;
import lombok.EqualsAndHashCode;
import org.dromara.autotable.annotation.TableIndex;
import org.dromara.autotable.annotation.TableIndexes;
import org.dromara.autotable.annotation.enums.IndexTypeEnum;

/** Uv实时宽表 */
@EqualsAndHashCode(callSuper = true)
@Data
@TableName("dws_realtime_supplier_uv")
@TableIndexes({
        @TableIndex(name = "event_time_id", fields = {"eventTime", "id"}),
        @TableIndex(name = "user_stat_metric_object", type = IndexTypeEnum.UNIQUE,
                fields = {"userId", "statDate", "metricType", "objectId"}),
        @TableIndex(name = "user_stat_metric", fields = {"userId", "statDate", "metricType"})
})
public class DwsRealtimeUvDO extends UvFieldsDO {
}
