package com.newzkl.platform.plugin.bi.infrastructure.entity.channel;

import com.newzkl.platform.plugin.bi.infrastructure.entity.BIBaseDO;
import com.newzkl.platform.plugin.bi.model.enums.BiEventType;
import lombok.Data;
import lombok.EqualsAndHashCode;
import org.dromara.autotable.annotation.ColumnType;
import org.dromara.autotable.annotation.mysql.MysqlTypeConstant;

/**
 * 门店流量宽表业务字段
 *
 * <p>一行 = 一次门店维度流量/履约/交易/存证/收藏增量 (+1), delta 行非快照, 查询侧 SUM 还原;
 * 实时表 dws_realtime_channel_store_flow, 日表 dws_day_channel_store_flow</p>
 */
@EqualsAndHashCode(callSuper = true)
@Data
public abstract class StoreFlowFieldsDO extends BIBaseDO {

    /** 归属门店 id (主体隔离 = 渠道商 user_id + 门店双维度) */
    protected Long storeId;

    /** 流量指标类型 (12 项指标的 flow 维度, 落库为枚举 name) */
    @ColumnType(value = MysqlTypeConstant.VARCHAR, length = 64)
    protected BiEventType flowType;

    /** 去重主体标识 (UV 类 = 访客账号, PV/计数类为 null) */
    protected String objectId;

    /** 增量 (事实级写入恒为 1, 聚合口径按 SUM) */
    protected Integer count;
}
