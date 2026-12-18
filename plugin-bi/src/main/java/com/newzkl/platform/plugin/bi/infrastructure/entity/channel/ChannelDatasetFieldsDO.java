package com.newzkl.platform.plugin.bi.infrastructure.entity.channel;

import com.newzkl.platform.plugin.bi.infrastructure.entity.BIBaseDO;
import com.newzkl.platform.plugin.bi.model.enums.DatasetTypeEnum;
import lombok.Data;
import lombok.EqualsAndHashCode;

/** 渠道商数据集宽表业务字段 */
@EqualsAndHashCode(callSuper = true)
@Data
public abstract class ChannelDatasetFieldsDO extends BIBaseDO {
    /** 数据集类型 */
    protected DatasetTypeEnum datasetType;
    /** 门店 id (门店级过滤维度, 渠道商级事件为 null) */
    protected Long storeId;
    /** 数据记录数 (事实级写入恒为 1, 聚合口径按 SUM) */
    protected Integer recordCount;
    /** 趋势日期 (事件业务日 yyyy-MM-dd, 走势查询按本列分组) */
    protected String trendDate;
}
