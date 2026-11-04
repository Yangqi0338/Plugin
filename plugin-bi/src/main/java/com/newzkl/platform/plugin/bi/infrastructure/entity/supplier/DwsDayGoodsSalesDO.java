package com.newzkl.platform.plugin.bi.infrastructure.entity.supplier;

import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;
import lombok.EqualsAndHashCode;
import org.dromara.autotable.annotation.ColumnNotNull;
import org.dromara.autotable.annotation.TableIndex;
import org.dromara.autotable.annotation.TableIndexes;

import java.time.LocalDate;

/** GoodsSales日宽表 */
@EqualsAndHashCode(callSuper = true)
@Data
@TableName("dws_day_supplier_goods_sales")
@TableIndexes({
        @TableIndex(name = "biz_date", fields = {"bizDate"}),
        @TableIndex(name = "user_stat_spu", fields = {"userId", "statDate", "spuId"})
})
public class DwsDayGoodsSalesDO extends GoodsSalesFieldsDO {

    /** 业务日期(归档分区) */
    @ColumnNotNull
    protected LocalDate bizDate;
}
