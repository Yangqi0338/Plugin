package com.newzkl.platform.plugin.bi.infrastructure.entity.admin;

import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;
import lombok.EqualsAndHashCode;
import org.dromara.autotable.annotation.ColumnNotNull;
import org.dromara.autotable.annotation.TableIndex;
import org.dromara.autotable.annotation.TableIndexes;

import java.time.LocalDate;

/** StoreGoodsSales日宽表 */
@EqualsAndHashCode(callSuper = true)
@Data
@TableName("dws_day_admin_store_goods_sales")
@TableIndexes(@TableIndex(name = "biz_date", fields = {"bizDate"}))
public class DwsDayStoreGoodsSalesDO extends StoreGoodsSalesFieldsDO {

    /** 业务日期 */
    @ColumnNotNull
    protected LocalDate bizDate;
}
