package com.newzkl.platform.plugin.bi.infrastructure.entity.dataset;

import com.baomidou.mybatisplus.annotation.TableName;
import com.newzkl.platform.plugin.bi.infrastructure.entity.BIBaseDO;
import com.newzkl.platform.plugin.bi.model.enums.DatasetTypeEnum;
import lombok.Data;
import lombok.EqualsAndHashCode;
import org.dromara.autotable.annotation.ColumnNotNull;
import org.dromara.autotable.annotation.ColumnType;
import org.dromara.autotable.annotation.Index;
import org.dromara.autotable.annotation.TableIndex;
import org.dromara.autotable.annotation.TableIndexes;
import org.dromara.autotable.annotation.enums.IndexTypeEnum;
import org.dromara.autotable.annotation.mysql.MysqlTypeConstant;

/**
 * 门店数据集明细快照
 *
 * <p>一行 = 一条存证计入一个数据集的行级明细, 支撑数据资源中心明细页分页;
 * 快照与 block_evidence.subject 同源 (上链成功事件带回, handler 组装一次)</p>
 */
@Data
@EqualsAndHashCode(callSuper = true)
@TableName(value = "bi_dataset_record", autoResultMap = true)
@TableIndexes({
        @TableIndex(name = "idx_dataset_record_user", fields = {"userId", "datasetType", "eventTime"}),
        @TableIndex(name = "idx_dataset_record_store", fields = {"storeId"})
})
public class StoreDatasetRecordDO extends BIBaseDO {

    /**
     * 数据集类型
     */
    @ColumnNotNull
    @Index(name = "idx_dataset_record_type")
    private DatasetTypeEnum datasetType;

    /**
     * 门店 id (门店级过滤维度, 渠道商级事件为 null)
     */
    private Long storeId;

    /**
     * 存证业务类型码 (BizType code)
     */
    private Integer bizType;

    /**
     * 存证业务编号 (单据号/SPU 编码原文, 明细追溯)
     */
    @ColumnType(value = MysqlTypeConstant.VARCHAR, length = 64)
    private String bizNo;

    /**
     * 展示快照 (block_evidence.subject 原文 JSON, 读侧解析为脱敏字段列表)
     */
    @ColumnType(value = MysqlTypeConstant.TEXT)
    private String snapshot;
}
