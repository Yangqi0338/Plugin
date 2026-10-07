package com.newzkl.platform.plugin.blockchain.infrastructure.adapt.repository;

import cn.hutool.core.util.StrUtil;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.metadata.IPage;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.newzkl.platform.base.common.core.mybatis.support.BaseLambdaUpdateWrapper;
import com.newzkl.platform.base.common.core.utils.common.TransferUtils;
import com.newzkl.platform.plugin.blockchain.domain.adapt.repository.EvidenceRepository;
import com.newzkl.platform.plugin.blockchain.infrastructure.dao.BlockEvidenceDAO;
import com.newzkl.platform.plugin.blockchain.infrastructure.entity.BlockEvidenceDO;
import com.newzkl.platform.plugin.blockchain.model.dto.BlockEvidenceDTO;
import com.newzkl.platform.plugin.blockchain.model.enums.EvidenceBizType;
import com.newzkl.platform.plugin.blockchain.model.enums.EvidenceStateEnum;
import com.newzkl.platform.plugin.blockchain.model.query.EvidenceQuery;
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
    public BlockEvidenceDTO findByBizTypeAndBizNo(EvidenceBizType bizType, String bizNo) {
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
    public List<BlockEvidenceDTO> listByState(EvidenceStateEnum state, Integer limit) {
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
        // 显式置空 fail_reason: 清掉历史失败原因, 成功记录不留陈旧告警信息
        return blockEvidenceDAO.update(new BaseLambdaUpdateWrapper<BlockEvidenceDO>()
                .set(BlockEvidenceDO::getContentHash, contentHash)
                .set(BlockEvidenceDO::getChainTxHash, chainTxHash)
                .set(BlockEvidenceDO::getEvidenceState, EvidenceStateEnum.SUCCESS)
                // 上链成功后 retry_count 归零
                .set(BlockEvidenceDO::getRetryCount, 0)
                .set(BlockEvidenceDO::getFailReason, null)
                .set(BlockEvidenceDO::getEvidenceTime, LocalDateTime.now())
                .eq(BlockEvidenceDO::getId, id)) > 0;
    }

    @Override
    public IPage<BlockEvidenceDTO> pageByQuery(EvidenceQuery query) {
        LambdaQueryWrapper<BlockEvidenceDO> wrapper = new LambdaQueryWrapper<BlockEvidenceDO>()
                .eq(query.getBizType() != null, BlockEvidenceDO::getBizType, query.getBizType())
                .eq(StrUtil.isNotBlank(query.getBizNo()), BlockEvidenceDO::getBizNo, query.getBizNo())
                .eq(StrUtil.isNotBlank(query.getEvidenceNo()), BlockEvidenceDO::getEvidenceNo, query.getEvidenceNo())
                .eq(query.getUserId() != null, BlockEvidenceDO::getUserId, query.getUserId())
                .orderByDesc(BlockEvidenceDO::getEvidenceTime);
        IPage<BlockEvidenceDO> source = blockEvidenceDAO.selectPage(
                new Page<>(query.getPageNo(), query.getPageSize()), wrapper);
        Page<BlockEvidenceDTO> page = new Page<>(source.getCurrent(), source.getSize(), source.getTotal());
        page.setRecords(TransferUtils.transfers(source.getRecords(), BlockEvidenceDTO.class));
        return page;
    }

    @Override
    public boolean updateRetry(Long id, String failReason, EvidenceStateEnum state) {
        return blockEvidenceDAO.update(new BaseLambdaUpdateWrapper<BlockEvidenceDO>()
                .set(BlockEvidenceDO::getFailReason, failReason)
                .set(BlockEvidenceDO::getEvidenceState, state)
                .setIncrBy(BlockEvidenceDO::getRetryCount, 1)
                .eq(BlockEvidenceDO::getId, id)) > 0;
    }
}
