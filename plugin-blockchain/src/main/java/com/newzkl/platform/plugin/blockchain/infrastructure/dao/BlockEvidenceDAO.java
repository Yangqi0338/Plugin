package com.newzkl.platform.plugin.blockchain.infrastructure.dao;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.newzkl.platform.base.common.core.mybatis.support.BaseLambdaQueryWrapper;
import com.newzkl.platform.plugin.blockchain.infrastructure.entity.BlockEvidenceDO;
import com.newzkl.platform.plugin.blockchain.model.query.EvidenceQuery;
import org.apache.ibatis.annotations.Mapper;

/**
 * 知链存证记录 DAO
 *
 * @author noah
 */
@Mapper
public interface BlockEvidenceDAO extends BaseMapper<BlockEvidenceDO> {

    /**
     * 构建存证查询条件 (按存证时间倒序)
     *
     * <p>主键等值条件仅在 query.id 非空时追加; 分页等既有调用不设置 id, 行为不变;
     * 账户/客户类型为数据权限圈定通道 (account_id in + account_type eq), 空参不拼;
     * 状态排除走 excludeState (!=, 上链中及以后); 等值状态条件 (CAS 守卫/单状态查询)
     * 由仓储直构 wrapper, 不进查询对象</p>
     *
     * @param query 筛选条件
     * @return 查询条件
     */
    default BaseLambdaQueryWrapper<BlockEvidenceDO> getLw(EvidenceQuery query) {
        BaseLambdaQueryWrapper<BlockEvidenceDO> lw = new BaseLambdaQueryWrapper<BlockEvidenceDO>()
                .notNullEq(BlockEvidenceDO::getId, query.getId())
                .notEmptyIn(BlockEvidenceDO::getAccountId, query.getAccountIdList())
                .notEmptyEq(BlockEvidenceDO::getAccountType, query.getAccountType())
                .notNullNe(BlockEvidenceDO::getEvidenceState, query.getExcludeState())
                ;
        lw.orderBy(query);
        return lw;
    }
}
