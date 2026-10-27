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
     * 核验历史 upsert (单条 SQL 命中一次 IO, 保持仓储方法纯净)
     *
     * <p>按 evidence_no 唯一索引兜底: 首次核验插入, 重复核验刷新核验时间;
     * 主键由仓储侧雪花生成后传入</p>
     *
     * @param log 核验历史记录
     * @return 影响行数
     */
    @Insert("insert into block_evidence_verify_log (id, evidence_id, evidence_no, biz_type, account_id, account_type, verify_time) "
            + "values (#{id}, #{evidenceId}, #{evidenceNo}, #{bizType}, #{accountId}, #{accountType}, #{verifyTime}) "
            + "on duplicate key update verify_time = values(verify_time)")
    int upsertVerifyLog(BlockEvidenceVerifyLogDO log);
}
