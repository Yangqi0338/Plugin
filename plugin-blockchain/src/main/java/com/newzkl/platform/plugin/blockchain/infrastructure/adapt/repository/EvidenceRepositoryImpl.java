package com.newzkl.platform.plugin.blockchain.infrastructure.adapt.repository;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.newzkl.platform.base.common.core.mybatis.support.BaseLambdaUpdateWrapper;
import com.newzkl.platform.base.common.core.utils.common.TransferUtils;
import com.newzkl.platform.plugin.blockchain.domain.EvidenceRepository;
import com.newzkl.platform.plugin.blockchain.infrastructure.dao.BlockEvidenceDAO;
import com.newzkl.platform.plugin.blockchain.infrastructure.entity.BlockEvidenceDO;
import com.newzkl.platform.plugin.blockchain.model.dto.BlockEvidenceDTO;
import com.newzkl.platform.plugin.blockchain.model.enums.EvidenceStateEnum;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Repository;

import java.time.LocalDateTime;
import java.util.List;

/**
 * 存证记录仓储实现
 *
 * <p>收发 {@link BlockEvidenceDTO}, 内部完成 DO&lt;-&gt;DTO 转换; 一个方法只命中一次持久化 IO,
 * 读组装/多表拼装上移 domain 编排</p>
 *
 * @author noah
 */
@Repository
@RequiredArgsConstructor
public class EvidenceRepositoryImpl implements EvidenceRepository {

    private final BlockEvidenceDAO blockEvidenceDAO;

    @Override
    public BlockEvidenceDTO findByBizTypeAndBizNo(Integer bizType, String bizNo) {
        BlockEvidenceDO entity = blockEvidenceDAO.selectOne(new LambdaQueryWrapper<BlockEvidenceDO>()
                .eq(BlockEvidenceDO::getBizType, bizType)
                .eq(BlockEvidenceDO::getBizNo, bizNo)
                .last("limit 1"));
        return TransferUtils.transfer(entity, BlockEvidenceDTO.class);
    }

    @Override
    public BlockEvidenceDTO findById(Long id) {
        BlockEvidenceDO entity = blockEvidenceDAO.selectById(id);
        return TransferUtils.transfer(entity, BlockEvidenceDTO.class);
    }

    @Override
    public Long create(BlockEvidenceDTO record) {
        BlockEvidenceDO entity = TransferUtils.transfer(record, BlockEvidenceDO.class);
        blockEvidenceDAO.insert(entity);
        return entity.getId();
    }

    @Override
    public List<BlockEvidenceDTO> listByState(String state, Integer limit) {
        LambdaQueryWrapper<BlockEvidenceDO> wrapper = new LambdaQueryWrapper<BlockEvidenceDO>()
                .eq(BlockEvidenceDO::getEvidenceState, state)
                .orderByAsc(BlockEvidenceDO::getId);
        if (limit != null) {
            wrapper.last("limit " + limit);
        }
        List<BlockEvidenceDO> list = blockEvidenceDAO.selectList(wrapper);
        return TransferUtils.transfers(list, BlockEvidenceDTO.class);
    }

    @Override
    public boolean updateResult(Long id, String contentHash, String chainTxHash) {
        BlockEvidenceDO entity = new BlockEvidenceDO();
        entity.setId(id);
        entity.setContentHash(contentHash);
        entity.setChainTxHash(chainTxHash);
        entity.setEvidenceState(EvidenceStateEnum.SUCCESS.getCode());
        // 上链成功后 retry_count 归零, 供节点后置处理重新计数
        entity.setRetryCount(0);
        entity.setEvidenceTime(LocalDateTime.now());
        return blockEvidenceDAO.updateById(entity) > 0;
    }

    @Override
    public boolean updateState(Long id, String state) {
        BlockEvidenceDO entity = new BlockEvidenceDO();
        entity.setId(id);
        entity.setEvidenceState(state);
        return blockEvidenceDAO.updateById(entity) > 0;
    }

    @Override
    public boolean updateRetry(Long id, String failReason, String state) {
        return blockEvidenceDAO.update(new BaseLambdaUpdateWrapper<BlockEvidenceDO>()
                .set(BlockEvidenceDO::getFailReason, failReason)
                .set(BlockEvidenceDO::getEvidenceState, state)
                .setIncrBy(BlockEvidenceDO::getRetryCount, 1)
                .eq(BlockEvidenceDO::getId, id)) > 0;
    }
}
