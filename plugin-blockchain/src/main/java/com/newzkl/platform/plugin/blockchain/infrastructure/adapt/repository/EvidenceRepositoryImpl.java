package com.newzkl.platform.plugin.blockchain.infrastructure.adapt.repository;
import com.newzkl.platform.base.common.core.mybatis.support.RepositorySupport;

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
import com.newzkl.platform.plugin.blockchain.model.enums.EvidenceBizType;
import com.newzkl.platform.base.common.core.model.enums.EvidenceStateEnum;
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
public class EvidenceRepositoryImpl extends RepositorySupport implements EvidenceRepository {

    private final BlockEvidenceDAO blockEvidenceDAO;

    private final BlockEvidenceVerifyLogDAO blockEvidenceVerifyLogDAO;

    @Override
    public BlockEvidenceDTO findByBizTypeAndBizNo(EvidenceBizType bizType, String bizNo) {
        EvidenceQuery query = new EvidenceQuery();
        query.setBizType(bizType);
        query.setBizNo(bizNo);
        BlockEvidenceDO entity = getOne(blockEvidenceDAO, blockEvidenceDAO.getLw(query));
        return TransferUtils.transfer(entity, BlockEvidenceDTO.class);
    }

    @Override
    public BlockEvidenceDTO findById(Long id) {
        BlockEvidenceDO entity = blockEvidenceDAO.selectById(id);
        return TransferUtils.transfer(entity, BlockEvidenceDTO.class);
    }

    @Override
    public BlockEvidenceDTO findByEvidenceNo(String evidenceNo) {
        EvidenceQuery query = new EvidenceQuery();
        query.setEvidenceNo(evidenceNo);
        BlockEvidenceDO entity = getOne(blockEvidenceDAO, blockEvidenceDAO.getLw(query));
        return TransferUtils.transfer(entity, BlockEvidenceDTO.class);
    }

    @Override
    public List<BlockEvidenceDTO> listRecentChained(int limit, Long accountId, Integer accountType) {
        List<BlockEvidenceDO> records = blockEvidenceDAO.selectList(
                new BaseLambdaQueryWrapper<BlockEvidenceDO>()
                        .notNullEq(BlockEvidenceDO::getAccountId, accountId)
                        .notNullEq(BlockEvidenceDO::getAccountType, accountType)
                        .in(BlockEvidenceDO::getEvidenceState,
                                EvidenceStateEnum.SUCCESS, EvidenceStateEnum.VERIFIED)
                        .orderByDesc(BlockEvidenceDO::getEvidenceTime)
                        .last("limit " + limit));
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
    public List<BlockEvidenceDTO> listByState(EvidenceStateEnum state, Integer limit) {
        EvidenceQuery query = new EvidenceQuery();
        query.setEvidenceState(state);
        query.resetQueryList(limit);
        Page<BlockEvidenceDO> page = blockEvidenceDAO.selectPage(RepositorySupport.page(query), blockEvidenceDAO.getLw(query));
        return TransferUtils.transfers(page.getRecords(), BlockEvidenceDTO.class);
    }

    @Override
    public boolean updateResult(Long id, String contentHash, String chainTxHash) {
        // 主查询主键条件仅在非空时拼入, 空主键原语义为命中 0 行, 此处显式短路避免误更新全表
        if (id == null) {
            return false;
        }
        EvidenceQuery query = new EvidenceQuery();
        query.setId(id);
        // 显式置空 fail_reason: 清掉历史失败原因, 成功记录不留陈旧告警信息
        return blockEvidenceDAO.update(blockEvidenceDAO.getLw(query).toUpdate()
                .set(BlockEvidenceDO::getContentHash, contentHash)
                .set(BlockEvidenceDO::getChainTxHash, chainTxHash)
                .set(BlockEvidenceDO::getEvidenceState, EvidenceStateEnum.SUCCESS)
                // 上链成功后 retry_count 归零
                .set(BlockEvidenceDO::getRetryCount, 0)
                .set(BlockEvidenceDO::getFailReason, null)
                .set(BlockEvidenceDO::getEvidenceTime, LocalDateTime.now())) > 0;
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
    public boolean updateRetry(Long id, String failReason, EvidenceStateEnum state) {
        // 主查询主键条件仅在非空时拼入, 空主键原语义为命中 0 行, 此处显式短路避免误更新全表
        if (id == null) {
            return false;
        }
        EvidenceQuery query = new EvidenceQuery();
        query.setId(id);
        BaseLambdaUpdateWrapper<BlockEvidenceDO> lw = blockEvidenceDAO.getLw(query).toUpdate();
        lw.set(BlockEvidenceDO::getFailReason, failReason)
                .set(BlockEvidenceDO::getEvidenceState, state);
        lw.setIncrBy(BlockEvidenceDO::getRetryCount, 1);
        return blockEvidenceDAO.update(lw) > 0;
    }

    @Override
    public boolean markChaining(Long id, Long feeCent) {
        // 主查询主键条件仅在非空时拼入, 空主键原语义为命中 0 行, 此处显式短路避免误更新全表
        if (id == null) {
            return false;
        }
        EvidenceQuery query = new EvidenceQuery();
        query.setId(id);
        // CAS 守卫 WAIT: 已推进(CHAINING)的记录条件更新 0 行, 扣费段重入不重复处理
        query.setEvidenceState(EvidenceStateEnum.WAIT);
        return blockEvidenceDAO.update(blockEvidenceDAO.getLw(query).toUpdate()
                .set(BlockEvidenceDO::getEvidenceState, EvidenceStateEnum.CHAINING)
                .set(BlockEvidenceDO::getFeeCent, feeCent)) > 0;
    }

    @Override
    public boolean markVerified(Long id) {
        if (id == null) {
            return false;
        }
        EvidenceQuery query = new EvidenceQuery();
        query.setId(id);
        // CAS 守卫 SUCCESS: 已核验/他态的记录条件更新 0 行, 并发核验只有一方推进
        query.setEvidenceState(EvidenceStateEnum.SUCCESS);
        return blockEvidenceDAO.update(blockEvidenceDAO.getLw(query).toUpdate()
                .set(BlockEvidenceDO::getEvidenceState, EvidenceStateEnum.VERIFIED)) > 0;
    }
}
