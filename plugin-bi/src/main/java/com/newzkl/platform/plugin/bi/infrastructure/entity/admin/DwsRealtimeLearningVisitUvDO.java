package com.newzkl.platform.plugin.bi.infrastructure.entity.admin;

import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;
import lombok.EqualsAndHashCode;
import org.dromara.autotable.annotation.TableIndex;
import org.dromara.autotable.annotation.TableIndexes;
import org.dromara.autotable.annotation.enums.IndexTypeEnum;

/** LearningVisitUv实时宽表 */
@EqualsAndHashCode(callSuper = true)
@Data
@TableName("dws_realtime_admin_learning_visit_uv")
@TableIndexes({
        @TableIndex(name = "event_time_id", fields = {"eventTime", "id"}),
        @TableIndex(name = "course_stat_date", fields = {"courseId", "statDate"}),
        @TableIndex(name = "course_stat_account", type = IndexTypeEnum.UNIQUE,
                fields = {"courseId", "statDate", "accountId"})
})
public class DwsRealtimeLearningVisitUvDO extends LearningVisitUvFieldsDO {
}
