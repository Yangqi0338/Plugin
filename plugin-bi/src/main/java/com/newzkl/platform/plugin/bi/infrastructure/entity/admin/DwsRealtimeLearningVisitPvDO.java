package com.newzkl.platform.plugin.bi.infrastructure.entity.admin;

import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;
import lombok.EqualsAndHashCode;
import org.dromara.autotable.annotation.TableIndex;
import org.dromara.autotable.annotation.TableIndexes;

/** LearningVisitPv实时宽表 */
@EqualsAndHashCode(callSuper = true)
@Data
@TableName("dws_realtime_admin_learning_visit_pv")
@TableIndexes({
        @TableIndex(name = "event_time_id", fields = {"eventTime", "id"}),
        @TableIndex(name = "course_id", fields = {"courseId"})
})
public class DwsRealtimeLearningVisitPvDO extends LearningVisitPvFieldsDO {
}
