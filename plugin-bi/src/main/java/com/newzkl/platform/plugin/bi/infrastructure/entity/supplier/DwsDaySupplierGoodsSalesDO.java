package com.newzkl.platform.plugin.bi.infrastructure.entity.supplier;

import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;
import lombok.EqualsAndHashCode;
import org.dromara.autotable.annotation.ColumnNotNull;
import org.dromara.autotable.annotation.TableIndex;
import org.dromara.autotable.annotation.TableIndexes;

import java.time.LocalDate;

/** SupplierGoodsSales日宽表 */
@EqualsAndHashCode(callSuper = true)
@Data
@TableName("dws_day_supplier_supplier_goods_sales")
@TableIndexes(@TableIndex(name = "biz_date", fields = {"bizDate"}))
public class DwsDaySupplierGoodsSalesDO extends SupplierGoodsSalesFieldsDO {

    /** 业务日期 */
    @ColumnNotNull
    protected LocalDate bizDate;
}
