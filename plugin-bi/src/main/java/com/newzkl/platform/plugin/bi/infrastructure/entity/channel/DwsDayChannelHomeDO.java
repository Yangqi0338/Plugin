package com.newzkl.platform.plugin.bi.infrastructure.entity.channel;

import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;
import lombok.EqualsAndHashCode;
import org.dromara.autotable.annotation.ColumnNotNull;
import org.dromara.autotable.annotation.TableIndex;
import org.dromara.autotable.annotation.TableIndexes;

import java.time.LocalDate;

/** ChannelHome日宽表 */
@EqualsAndHashCode(callSuper = true)
@Data
@TableName("dws_day_channel_channel_home")
@TableIndexes(@TableIndex(name = "biz_date", fields = {"bizDate"}))
public class DwsDayChannelHomeDO extends ChannelHomeFieldsDO {

    /** 业务日期 */
    @ColumnNotNull
    protected LocalDate bizDate;
}
