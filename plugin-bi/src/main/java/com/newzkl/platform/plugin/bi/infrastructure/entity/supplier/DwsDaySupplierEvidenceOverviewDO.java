package com.newzkl.platform.plugin.bi.infrastructure.entity.supplier;

import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;
import lombok.EqualsAndHashCode;
import org.dromara.autotable.annotation.ColumnNotNull;
import org.dromara.autotable.annotation.TableIndex;
import org.dromara.autotable.annotation.TableIndexes;

import java.time.LocalDate;

/** 供应商存证链总览日宽表 */
@EqualsAndHashCode(callSuper = true)
@Data
@TableName("dws_day_supplier_supplier_evidence_overview")
@TableIndexes(@TableIndex(name = "biz_date", fields = {"bizDate"}))
public class DwsDaySupplierEvidenceOverviewDO extends SupplierEvidenceOverviewFieldsDO {

    /** 业务日期 */
    @ColumnNotNull
    protected LocalDate bizDate;
}
