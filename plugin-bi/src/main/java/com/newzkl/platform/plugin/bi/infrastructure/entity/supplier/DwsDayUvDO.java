package com.newzkl.platform.plugin.bi.infrastructure.entity.supplier;

import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;
import lombok.EqualsAndHashCode;
import org.dromara.autotable.annotation.ColumnNotNull;
import org.dromara.autotable.annotation.TableIndex;
import org.dromara.autotable.annotation.TableIndexes;
import org.dromara.autotable.annotation.enums.IndexTypeEnum;

import java.time.LocalDate;

/** Uv日宽表 */
@EqualsAndHashCode(callSuper = true)
@Data
@TableName("dws_day_supplier_uv")
@TableIndexes({
        @TableIndex(name = "biz_date", fields = {"bizDate"}),
        @TableIndex(name = "user_stat_metric_object", type = IndexTypeEnum.UNIQUE,
                fields = {"userId", "statDate", "metricType", "objectId"}),
        @TableIndex(name = "user_stat_metric", fields = {"userId", "statDate", "metricType"})
})
public class DwsDayUvDO extends UvFieldsDO {

    /** 业务日期(归档分区) */
    @ColumnNotNull
    protected LocalDate bizDate;
}
