package com.newzkl.platform.plugin.bi.infrastructure.entity.admin;

import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;
import lombok.EqualsAndHashCode;
import org.dromara.autotable.annotation.ColumnNotNull;
import org.dromara.autotable.annotation.TableIndex;
import org.dromara.autotable.annotation.TableIndexes;

import java.time.LocalDate;

/** 存证类型统计日宽表 */
@EqualsAndHashCode(callSuper = true)
@Data
@TableName("dws_day_admin_evidence_type")
@TableIndexes(@TableIndex(name = "biz_date", fields = {"bizDate"}))
public class DwsDayEvidenceTypeDO extends EvidenceTypeFieldsDO {

    /** 业务日期 */
    @ColumnNotNull
    protected LocalDate bizDate;
}
