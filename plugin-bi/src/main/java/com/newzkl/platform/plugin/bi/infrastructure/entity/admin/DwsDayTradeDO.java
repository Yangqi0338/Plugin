package com.newzkl.platform.plugin.bi.infrastructure.entity.admin;

import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;
import lombok.EqualsAndHashCode;
import org.dromara.autotable.annotation.ColumnNotNull;
import org.dromara.autotable.annotation.TableIndex;
import org.dromara.autotable.annotation.TableIndexes;

import java.time.LocalDate;

/** Trade日宽表 */
@EqualsAndHashCode(callSuper = true)
@Data
@TableName("dws_day_admin_trade")
@TableIndexes(@TableIndex(name = "biz_date", fields = {"bizDate"}))
public class DwsDayTradeDO extends TradeFieldsDO {

    /** 业务日期 */
    @ColumnNotNull
    protected LocalDate bizDate;
}
