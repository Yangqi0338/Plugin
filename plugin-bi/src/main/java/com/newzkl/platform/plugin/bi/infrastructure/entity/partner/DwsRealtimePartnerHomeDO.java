package com.newzkl.platform.plugin.bi.infrastructure.entity.partner;

import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;
import lombok.EqualsAndHashCode;
import org.dromara.autotable.annotation.TableIndex;
import org.dromara.autotable.annotation.TableIndexes;

/** PartnerHome实时宽表 */
@EqualsAndHashCode(callSuper = true)
@Data
@TableName("dws_realtime_partner_partner_home")
@TableIndexes(@TableIndex(name = "event_time_id", fields = {"eventTime", "id"}))
public class DwsRealtimePartnerHomeDO extends PartnerHomeFieldsDO {
}
