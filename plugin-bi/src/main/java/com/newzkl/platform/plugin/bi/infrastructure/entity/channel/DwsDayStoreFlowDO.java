package com.newzkl.platform.plugin.bi.infrastructure.entity.channel;

import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;
import lombok.EqualsAndHashCode;
import org.dromara.autotable.annotation.ColumnNotNull;
import org.dromara.autotable.annotation.TableIndex;
import org.dromara.autotable.annotation.TableIndexes;

import java.time.LocalDate;

/** StoreFlow日宽表 */
@EqualsAndHashCode(callSuper = true)
@Data
@TableName("dws_day_channel_store_flow")
@TableIndexes({
        @TableIndex(name = "biz_date", fields = {"bizDate"}),
        @TableIndex(name = "user_store_flow_biz_date", fields = {"userId", "storeId", "flowType", "bizDate"})
})
public class DwsDayStoreFlowDO extends StoreFlowFieldsDO {

    /** 业务日期 */
    @ColumnNotNull
    protected LocalDate bizDate;
}
