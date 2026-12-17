package com.newzkl.platform.plugin.bi.infrastructure.entity.admin;

import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;
import lombok.EqualsAndHashCode;
import org.dromara.autotable.annotation.ColumnNotNull;
import org.dromara.autotable.annotation.TableIndex;
import org.dromara.autotable.annotation.TableIndexes;

import java.time.LocalDate;

/** 主体统计日宽表 */
@EqualsAndHashCode(callSuper = true)
@Data
@TableName("dws_day_admin_participant_type")
@TableIndexes(@TableIndex(name = "biz_date", fields = {"bizDate"}))
public class DwsDayParticipantTypeDO extends ParticipantTypeFieldsDO {
    /** 业务日期 */
    @ColumnNotNull
    protected LocalDate bizDate;
}
