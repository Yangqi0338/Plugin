package com.newzkl.platform.plugin.bi.infrastructure.entity.admin;

import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;
import lombok.EqualsAndHashCode;
import org.dromara.autotable.annotation.TableIndex;
import org.dromara.autotable.annotation.TableIndexes;

/** MonthSummary实时宽表 */
@EqualsAndHashCode(callSuper = true)
@Data
@TableName("dws_realtime_admin_month_summary")
@TableIndexes(@TableIndex(name = "event_time_id", fields = {"eventTime", "id"}))
public class DwsRealtimeMonthSummaryDO extends MonthSummaryFieldsDO {
}
