package com.newzkl.platform.plugin.blockchain.infrastructure.dao;

import cn.hutool.core.util.StrUtil;
import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.newzkl.platform.base.common.core.model.enums.EvidenceStateEnum;
import com.newzkl.platform.base.common.core.mybatis.support.BaseLambdaQueryWrapper;
import com.newzkl.platform.plugin.blockchain.infrastructure.entity.BlockEvidenceDO;
import com.newzkl.platform.plugin.blockchain.model.enums.EvidenceBizType;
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
     * 构建存证分页查询条件 (按存证时间倒序)
     *
     * <p>主键等值条件仅在 query.id 非空时追加; 分页等既有调用不设置 id, 行为不变</p>
     *
     * @param query 筛选条件
     * @return 查询条件
     */
    default BaseLambdaQueryWrapper<BlockEvidenceDO> getLw(EvidenceQuery query) {
        BaseLambdaQueryWrapper<BlockEvidenceDO> lw = new BaseLambdaQueryWrapper<BlockEvidenceDO>()
                .notNullEq(BlockEvidenceDO::getId, query.getId())
                .notEmptyEq(BlockEvidenceDO::getBizType, query.getBizType())
                .notEmptyEq(BlockEvidenceDO::getBizNo, query.getBizNo())
                .notEmptyEq(BlockEvidenceDO::getEvidenceNo, query.getEvidenceNo())
                .notEmptyEq(BlockEvidenceDO::getAccountId, query.getAccountId())
                .notEmptyEq(BlockEvidenceDO::getEvidenceState, query.getEvidenceState())
                ;
        lw.orderByDesc(BlockEvidenceDO::getEvidenceTime);
        lw.orderBy(query);
        return lw;
    }
}
