package com.newzkl.platform.plugin.bi.infrastructure.entity.admin;

import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;
import lombok.EqualsAndHashCode;
import org.dromara.autotable.annotation.ColumnNotNull;
import org.dromara.autotable.annotation.TableIndex;
import org.dromara.autotable.annotation.TableIndexes;

import java.time.LocalDate;

/** LearningVisitPv日宽表 */
@EqualsAndHashCode(callSuper = true)
@Data
@TableName("dws_day_admin_learning_visit_pv")
@TableIndexes({
        @TableIndex(name = "biz_date", fields = {"bizDate"}),
        @TableIndex(name = "course_id", fields = {"courseId"})
})
public class DwsDayLearningVisitPvDO extends LearningVisitPvFieldsDO {

    /** 业务日期(归档分区) */
    @ColumnNotNull
    protected LocalDate bizDate;
}
