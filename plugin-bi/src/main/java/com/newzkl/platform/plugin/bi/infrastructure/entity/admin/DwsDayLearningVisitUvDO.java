package com.newzkl.platform.plugin.bi.infrastructure.entity.admin;

import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;
import lombok.EqualsAndHashCode;
import org.dromara.autotable.annotation.ColumnNotNull;
import org.dromara.autotable.annotation.TableIndex;
import org.dromara.autotable.annotation.TableIndexes;
import org.dromara.autotable.annotation.enums.IndexTypeEnum;

import java.time.LocalDate;

/** LearningVisitUv日宽表 */
@EqualsAndHashCode(callSuper = true)
@Data
@TableName("dws_day_admin_learning_visit_uv")
@TableIndexes({
        @TableIndex(name = "biz_date", fields = {"bizDate"}),
        @TableIndex(name = "course_stat_date", fields = {"courseId", "statDate"}),
        @TableIndex(name = "course_stat_account", type = IndexTypeEnum.UNIQUE,
                fields = {"courseId", "statDate", "accountId"})
})
public class DwsDayLearningVisitUvDO extends LearningVisitUvFieldsDO {

    /** 业务日期(归档分区) */
    @ColumnNotNull
    protected LocalDate bizDate;
}
