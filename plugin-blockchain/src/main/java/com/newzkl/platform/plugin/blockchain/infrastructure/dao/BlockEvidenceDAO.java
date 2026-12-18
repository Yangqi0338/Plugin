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
     * 构建存证查询条件 (按存证时间倒序; 账户/客户类型为数据权限圈定通道空参不拼)
     */
    default BaseLambdaQueryWrapper<BlockEvidenceDO> getLw(EvidenceQuery query) {
        BaseLambdaQueryWrapper<BlockEvidenceDO> lw = new BaseLambdaQueryWrapper<BlockEvidenceDO>()
                .notNullEq(BlockEvidenceDO::getId, query.getId())
                .notEmptyIn(BlockEvidenceDO::getAccountId, query.getAccountIdList())
                .notEmptyEq(BlockEvidenceDO::getAccountType, query.getAccountType())
                .notNullEq(BlockEvidenceDO::getEvidenceState, query.getEvidenceState())
                .notNullNe(BlockEvidenceDO::getEvidenceState, query.getExcludeState())
                .notEmptyIn(BlockEvidenceDO::getBizType, query.getBizTypeList())
                .notNullEq(BlockEvidenceDO::getStoreId, query.getStoreId())
                ;
        // 关键字: 摘要 (商品名称/订单号) 与存证编号 (上链编码) 双列 or 模糊
        lw.andLike(query.getKeyword(), BlockEvidenceDO::getSummary, BlockEvidenceDO::getEvidenceNo);
        lw.orderBy(query);
        return lw;
    }
}
