package com.newzkl.platform.plugin.bi.infrastructure.entity.supplier;

import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;
import lombok.EqualsAndHashCode;
import org.dromara.autotable.annotation.TableIndex;
import org.dromara.autotable.annotation.TableIndexes;

/**
 * 视频素材实时统计宽表
 */
@EqualsAndHashCode(callSuper = true)
@Data
@TableName("dws_realtime_supplier_video_material")
@TableIndexes({
        @TableIndex(name = "event_time_id", fields = {"eventTime", "id"}),
        @TableIndex(name = "user_material", fields = {"userId", "materialId"})
})
public class DwsRealtimeVideoMaterialDO extends VideoMaterialFieldsDO {
}
