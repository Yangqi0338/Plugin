package com.newzkl.platform.plugin.bi.infrastructure.dao.dataset;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.newzkl.platform.plugin.bi.infrastructure.entity.dataset.ChannelDatasetRecordDO;
import org.apache.ibatis.annotations.Insert;
import org.apache.ibatis.annotations.Mapper;

/**
 * 渠道商数据集明细快照数据访问
 */
@Mapper
public interface ChannelDatasetRecordDAO extends BaseMapper<ChannelDatasetRecordDO> {

    /**
     * 幂等写入明细快照
     *
     * <p>event_id 唯一键挡住重复投递, 已存在时不覆盖</p>
     *
     * @param row 快照行
     * @return 命中行数
     */
    @Insert("""
            INSERT INTO bi_dataset_record
                (id, client, user_id, event_type, event_time, fact_id, event_id,
                 dataset_type, store_id, biz_type, biz_no, snapshot)
            VALUES (#{id}, #{client}, #{userId}, #{eventType}, #{eventTime}, #{factId}, #{eventId},
                    #{datasetType}, #{storeId}, #{bizType}, #{bizNo}, #{snapshot})
            ON DUPLICATE KEY UPDATE event_id = event_id
            """)
    int insertIgnore(ChannelDatasetRecordDO row);
}
