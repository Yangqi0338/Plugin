package com.newzkl.platform.plugin.bi.infrastructure.entity.dataset;

import com.baomidou.mybatisplus.annotation.TableName;
import com.newzkl.platform.base.common.core.mybatis.entity.BaseIdDO;
import com.newzkl.platform.plugin.bi.model.enums.DatasetTypeEnum;
import lombok.Data;
import lombok.EqualsAndHashCode;
import org.dromara.autotable.annotation.ColumnNotNull;
import org.dromara.autotable.annotation.ColumnType;
import org.dromara.autotable.annotation.TableIndex;
import org.dromara.autotable.annotation.TableIndexes;
import org.dromara.autotable.annotation.enums.IndexTypeEnum;
import org.dromara.autotable.annotation.mysql.MysqlTypeConstant;

import java.time.LocalDateTime;

/**
 * 数据集动态快照
 *
 * <p>12h 汇总任务的批次快照: 同一 summaryTime 为一批, 每批按 主体+门店+数据集 一行;
 * 差值法增量不受宽表日归档影响。只服务数据资源中心动态卡片, 不进 BI 看板宽表</p>
 */
@Data
@EqualsAndHashCode(callSuper = true)
@TableName("bi_dataset_dynamic")
@TableIndexes({
        @TableIndex(name = "idx_dataset_dynamic_batch", fields = {"userId", "storeId", "summaryTime"})
})
public class DatasetDynamicDO extends BaseIdDO {

    /**
     * 渠道商账号 (数据隔离)
     */
    @ColumnNotNull
    private Long userId;

    /**
     * 门店 id (可空, 空=渠道商级事件, 查询侧按 IS NULL 匹配)
     */
    private Long storeId;

    /**
     * 数据集类型
     */
    @ColumnNotNull
    private DatasetTypeEnum datasetType;

    /**
     * 本期新增量 (当前累计-上次快照累计, 无基线时=累计)
     */
    @ColumnNotNull
    private Long incrementCount;

    /**
     * 快照时累计数据条数 (差值法基线)
     */
    @ColumnNotNull
    private Long totalCount;

    /**
     * 汇总批次时间 (同行同批, 查询取最新批)
     */
    @ColumnNotNull
    private LocalDateTime summaryTime;

    /**
     * 创建时间
     */
    private LocalDateTime createTime;

    /**
     * 更新时间
     */
    private LocalDateTime updateTime;
}
