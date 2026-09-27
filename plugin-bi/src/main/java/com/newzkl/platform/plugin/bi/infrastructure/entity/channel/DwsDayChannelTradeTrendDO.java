package com.newzkl.platform.plugin.bi.infrastructure.entity.channel;

import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;
import lombok.EqualsAndHashCode;
import org.dromara.autotable.annotation.ColumnNotNull;
import org.dromara.autotable.annotation.TableIndex;
import org.dromara.autotable.annotation.TableIndexes;

import java.time.LocalDate;

/** ChannelTradeTrend日宽表 */
@EqualsAndHashCode(callSuper = true)
@Data
@TableName("dws_day_channel_channel_trade_trend")
@TableIndexes(@TableIndex(name = "biz_date", fields = {"bizDate"}))
public class DwsDayChannelTradeTrendDO extends ChannelTradeTrendFieldsDO {

    /** 业务日期 */
    @ColumnNotNull
    protected LocalDate bizDate;
}
