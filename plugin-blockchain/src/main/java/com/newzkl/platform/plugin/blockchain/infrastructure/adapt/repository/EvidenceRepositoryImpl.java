package com.newzkl.platform.plugin.blockchain.infrastructure.adapt.repository;

import cn.hutool.core.util.StrUtil;
import com.newzkl.platform.base.common.core.mybatis.support.RepositorySupport;

import com.baomidou.mybatisplus.core.conditions.query.QueryWrapper;
import com.baomidou.mybatisplus.core.metadata.IPage;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.newzkl.platform.base.common.core.mybatis.support.BaseLambdaQueryWrapper;
import com.newzkl.platform.base.common.core.mybatis.support.BaseLambdaUpdateWrapper;
import com.newzkl.platform.base.common.core.utils.common.TransferUtils;
import com.newzkl.platform.base.common.core.utils.generator.SnowflakeGenerator;
import com.newzkl.platform.plugin.blockchain.domain.adapt.repository.EvidenceRepository;
import com.newzkl.platform.plugin.blockchain.infrastructure.dao.BlockEvidenceDAO;
import com.newzkl.platform.plugin.blockchain.infrastructure.dao.BlockEvidenceVerifyLogDAO;
import com.newzkl.platform.plugin.blockchain.infrastructure.entity.BlockEvidenceDO;
import com.newzkl.platform.plugin.blockchain.infrastructure.entity.BlockEvidenceVerifyLogDO;
import com.newzkl.platform.plugin.blockchain.model.dto.BlockEvidenceDTO;
import com.newzkl.platform.plugin.blockchain.model.dto.EvidenceVerifyLogDTO;
import com.newzkl.platform.base.common.ddd.model.enums.blockchain.BlockchainEnum.BizType;
import com.newzkl.platform.base.common.ddd.model.enums.blockchain.BlockchainEnum.State;
import com.newzkl.platform.plugin.blockchain.model.query.EvidenceQuery;
import com.newzkl.platform.plugin.blockchain.model.update.EvidenceUpdate;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Repository;

import java.time.LocalDateTime;
import java.util.Collection;
import java.util.List;
import java.util.Map;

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
public class EvidenceRepositoryImpl extends RepositorySupport implements EvidenceRepository {

    private final BlockEvidenceDAO blockEvidenceDAO;

    private final BlockEvidenceVerifyLogDAO blockEvidenceVerifyLogDAO;

    @Override
    public BlockEvidenceDTO find(Long id, BizType bizType, String bizNo, Integer accountType) {
        if (id == null && bizType == null && StrUtil.isEmpty(bizNo)) {
            throw new IllegalArgumentException("存证查询条件不能全空");
        }
        BlockEvidenceDO entity = getOne(blockEvidenceDAO, new BaseLambdaQueryWrapper<BlockEvidenceDO>()
                .notNullEq(BlockEvidenceDO::getId, id)
                .notEmptyEq(BlockEvidenceDO::getBizType, bizType)
                .notEmptyEq(BlockEvidenceDO::getBizNo, bizNo)
                .notNullEq(BlockEvidenceDO::getAccountType, accountType));
        return TransferUtils.transfer(entity, BlockEvidenceDTO.class);
    }

    @Override
    public BlockEvidenceDTO findByEvidenceNo(String evidenceNo) {
        if (StrUtil.isEmpty(evidenceNo)) {
            return null;
        }
        BlockEvidenceDO entity = blockEvidenceDAO.selectOne(new BaseLambdaQueryWrapper<BlockEvidenceDO>()
                .eq(BlockEvidenceDO::getEvidenceNo, evidenceNo)
                .last("limit 1"));
        return TransferUtils.transfer(entity, BlockEvidenceDTO.class);
    }

    @Override
    public BlockEvidenceDTO findByCertNo(String certNo) {
        if (StrUtil.isEmpty(certNo)) {
            return null;
        }
        BlockEvidenceDO entity = blockEvidenceDAO.selectOne(new BaseLambdaQueryWrapper<BlockEvidenceDO>()
                .eq(BlockEvidenceDO::getCertNo, certNo)
                .last("limit 1"));
        return TransferUtils.transfer(entity, BlockEvidenceDTO.class);
    }

    @Override
    public List<BlockEvidenceDTO> listRecentChained(int limit, Long accountId, Integer accountType) {
        List<BlockEvidenceDO> records = blockEvidenceDAO.selectList(
                new BaseLambdaQueryWrapper<BlockEvidenceDO>()
                        .notNullEq(BlockEvidenceDO::getAccountId, accountId)
                        .notNullEq(BlockEvidenceDO::getAccountType, accountType)
                        .in(BlockEvidenceDO::getEvidenceState,
                                State.SUCCESS, State.VERIFIED)
                        .orderByDesc(BlockEvidenceDO::getEvidenceTime)
                        .last("limit " + limit));
        return TransferUtils.transfers(records, BlockEvidenceDTO.class);
    }

    @Override
    public List<BlockEvidenceDTO> listByBizNos(BizType bizType, Collection<String> bizNos, Integer accountType) {
        if (bizNos == null || bizNos.isEmpty()) {
            return List.of();
        }
        List<BlockEvidenceDO> records = blockEvidenceDAO.selectList(new BaseLambdaQueryWrapper<BlockEvidenceDO>()
                .notEmptyEq(BlockEvidenceDO::getBizType, bizType)
                .notNullEq(BlockEvidenceDO::getAccountType, accountType)
                .in(BlockEvidenceDO::getBizNo, bizNos)
                .in(BlockEvidenceDO::getEvidenceState, State.SUCCESS, State.VERIFIED));
        return TransferUtils.transfers(records, BlockEvidenceDTO.class);
    }

    @Override
    public List<BlockEvidenceDTO> listAllByBizNos(BizType bizType, Collection<String> bizNos, Integer accountType) {
        if (bizNos == null || bizNos.isEmpty()) {
            return List.of();
        }
        List<BlockEvidenceDO> records = blockEvidenceDAO.selectList(new BaseLambdaQueryWrapper<BlockEvidenceDO>()
                .notEmptyEq(BlockEvidenceDO::getBizType, bizType)
                .notNullEq(BlockEvidenceDO::getAccountType, accountType)
                .in(BlockEvidenceDO::getBizNo, bizNos));
        return TransferUtils.transfers(records, BlockEvidenceDTO.class);
    }

    @Override
    public List<BlockEvidenceDTO> listAllByGroupNo(String bizGroupNo, Integer accountType) {
        if (StrUtil.isBlank(bizGroupNo)) {
            return List.of();
        }
        List<BlockEvidenceDO> records = blockEvidenceDAO.selectList(new BaseLambdaQueryWrapper<BlockEvidenceDO>()
                .notNullEq(BlockEvidenceDO::getAccountType, accountType)
                .eq(BlockEvidenceDO::getBizGroupNo, bizGroupNo)
                .orderByAsc(BlockEvidenceDO::getBizTime)
                .orderByAsc(BlockEvidenceDO::getId));
        return TransferUtils.transfers(records, BlockEvidenceDTO.class);
    }

    @Override
    public void saveVerifyLog(BlockEvidenceDTO record) {
        BlockEvidenceVerifyLogDO log = new BlockEvidenceVerifyLogDO();
        log.setId(SnowflakeGenerator.getSnowflakeId());
        log.setEvidenceId(record.getId());
        log.setEvidenceNo(record.getEvidenceNo());
        log.setBizType(record.getBizType());
        log.setAccountId(record.getAccountId());
        log.setAccountType(record.getAccountType());
        log.setVerifyTime(LocalDateTime.now());
        blockEvidenceVerifyLogDAO.upsertVerifyLog(log);
    }

    @Override
    public List<EvidenceVerifyLogDTO> listRecentVerifyLogs(int limit, Long accountId, Integer accountType) {
        List<BlockEvidenceVerifyLogDO> logs = blockEvidenceVerifyLogDAO.selectList(
                new BaseLambdaQueryWrapper<BlockEvidenceVerifyLogDO>()
                        .notNullEq(BlockEvidenceVerifyLogDO::getAccountId, accountId)
                        .notNullEq(BlockEvidenceVerifyLogDO::getAccountType, accountType)
                        .orderByDesc(BlockEvidenceVerifyLogDO::getVerifyTime)
                        .last("limit " + limit));
        return TransferUtils.transfers(logs, EvidenceVerifyLogDTO.class);
    }

    @Override
    public Long create(BlockEvidenceDTO record) {
        BlockEvidenceDO entity = TransferUtils.transfer(record, BlockEvidenceDO.class);
        blockEvidenceDAO.insert(entity);
        return entity.getId();
    }

    @Override
    public IPage<BlockEvidenceDTO> pageByQuery(EvidenceQuery query) {
        Page<BlockEvidenceDO> source = blockEvidenceDAO.selectPage(
                RepositorySupport.page(query), blockEvidenceDAO.getLw(query));
        Page<BlockEvidenceDTO> page = new Page<>(source.getCurrent(), source.getSize(), source.getTotal());
        page.setRecords(TransferUtils.transfers(source.getRecords(), BlockEvidenceDTO.class));
        return page;
    }

    @Override
    public boolean update(EvidenceUpdate update) {
        if (update == null || update.getId() == null) {
            return false;
        }
        BaseLambdaUpdateWrapper<BlockEvidenceDO> lw = new BaseLambdaUpdateWrapper<>();
        lw.eq(BlockEvidenceDO::getId, update.getId());
        if (update.getExpect() != null) {
            lw.eq(BlockEvidenceDO::getEvidenceState, update.getExpect());
        }
        lw.set(BlockEvidenceDO::getEvidenceState, update.getTarget());
        if (update.getFailReason() != null) {
            lw.set(BlockEvidenceDO::getFailReason, update.getFailReason());
        }
        if (update.getContentHash() != null) {
            lw.set(BlockEvidenceDO::getContentHash, update.getContentHash());
        }
        if (update.getChainTxHash() != null) {
            lw.set(BlockEvidenceDO::getChainTxHash, update.getChainTxHash());
        }
        if (update.getBlockHeight() != null) {
            lw.set(BlockEvidenceDO::getBlockHeight, update.getBlockHeight());
        }
        if (update.isCountRetry()) {
            lw.setIncrBy(BlockEvidenceDO::getRetryCount, 1);
        }
        // 成功终态: 回填存证时间, 重试计数归零并清历史失败原因
        if (update.getTarget() == State.SUCCESS) {
            lw.set(BlockEvidenceDO::getEvidenceTime, LocalDateTime.now());
            lw.set(BlockEvidenceDO::getRetryCount, 0);
            lw.set(BlockEvidenceDO::getFailReason, null);
        }
        return blockEvidenceDAO.update(lw) > 0;
    }

    @Override
    public Long latestBlockHeight() {
        Map<String, Object> row = blockEvidenceDAO.selectMaps(new QueryWrapper<BlockEvidenceDO>()
                .select("max(block_height) AS blockHeight")).stream().findFirst().orElse(null);
        return row == null || row.get("blockHeight") == null ? null : ((Number) row.get("blockHeight")).longValue();
    }
}
