package com.newzkl.platform.plugin.blockchain.infrastructure.dao;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.newzkl.platform.plugin.blockchain.infrastructure.entity.BlockEvidenceVerifyLogDO;
import org.apache.ibatis.annotations.Insert;
import org.apache.ibatis.annotations.Mapper;

/**
 * 存证核验历史记录 DAO
 *
 * @author noah
 */
@Mapper
public interface BlockEvidenceVerifyLogDAO extends BaseMapper<BlockEvidenceVerifyLogDO> {

    /**
     * 核验历史 upsert (按 evidence_no 唯一索引兜底: 首核插入, 重复核验刷新核验时间)
     */
    @Insert("insert into block_evidence_verify_log (id, evidence_id, evidence_no, biz_type, account_id, account_type, verify_time) "
            + "values (#{id}, #{evidenceId}, #{evidenceNo}, #{bizType}, #{accountId}, #{accountType}, #{verifyTime}) "
            + "on duplicate key update verify_time = values(verify_time)")
    int upsertVerifyLog(BlockEvidenceVerifyLogDO log);
}
