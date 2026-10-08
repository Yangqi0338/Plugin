package com.newzkl.platform.plugin.blockchain.domain.impl;

import cn.hutool.core.date.DateUtil;
import cn.hutool.core.util.StrUtil;
import cn.hutool.json.JSONObject;
import com.baomidou.mybatisplus.core.metadata.IPage;
import com.newzkl.platform.base.common.core.utils.generator.SnowflakeGenerator;
import com.newzkl.platform.plugin.blockchain.domain.EvidenceDomain;
import com.newzkl.platform.plugin.blockchain.domain.adapt.repository.EvidenceRepository;
import com.newzkl.platform.plugin.blockchain.domain.adapt.api.EvidenceSubmitApi;
import com.newzkl.platform.plugin.blockchain.config.BlockchainEvidenceProperties;
import com.newzkl.platform.plugin.blockchain.model.dto.BlockEvidenceDTO;
import com.newzkl.platform.plugin.blockchain.model.enums.EvidenceBizType;
import com.newzkl.platform.plugin.blockchain.model.query.EvidenceQuery;
import com.newzkl.platform.base.common.core.model.enums.EvidenceStateEnum;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.dao.DuplicateKeyException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.transaction.support.TransactionTemplate;

import java.time.LocalDateTime;
import java.util.List;

/**
 * 知链存证领域实现
 *
 * <p>编排持久化端口与存证提交端口: 发送侧幂等落库; 任务侧"链上预查 → 提交上链 →
 * 事务提交(回填 SUCCESS + 节点后置业务冗余)", 预查防重复上链, 多实例并发由调用方分布式锁防护。
 * 存证编号在落库时即由雪花算法生成, WAIT 记录起即可对外追溯</p>
 *
 * @author noah
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class EvidenceDomainImpl implements EvidenceDomain {
    /**
     * 存证编号前缀
     */
    private static final String EVIDENCE_NO_PREFIX = "CKC";

    private final EvidenceRepository evidenceRepository;

    private final EvidenceSubmitApi evidenceSubmitApi;

    private final EvidenceNodeDispatcher evidenceNodeDispatcher;

    private final PlatformTransactionManager transactionManager;

    /**
     * 发送前幂等落一条待上链记录
     *
     * <p>查重与插入两步, 事务保证一致性; 并发下唯一索引兜底;
     * 存证编号落库时即生成(雪花算法), 与上链成败解耦</p>
     */
    @Transactional
    @Override
    public boolean preEvidence(BlockEvidenceDTO record) {
        if (record.getEvidenceState() == null) {
            record.setEvidenceState(EvidenceStateEnum.WAIT);
        }
        record.setEvidenceNo(generateEvidenceNo());
        if (evidenceRepository.findByBizTypeAndBizNo(record.getBizType(), record.getBizNo()) != null) {
            return false;
        }
        try {
            evidenceRepository.create(record);
            return true;
        } catch (DuplicateKeyException e) {
            // 并发窗口撞唯一索引, 视为已存在, 不阻断发送
            log.info("存证记录并发重复, bizType : {}, bizNo : {}", record.getBizType(), record.getBizNo());
            return false;
        }
    }

    @Override
    public List<BlockEvidenceDTO> listWaiting(int limit) {
        return evidenceRepository.listByState(EvidenceStateEnum.WAIT, limit);
    }

    @Override
    public void process(BlockEvidenceDTO record) {
        // TODO 哈希源待定: 原 content 字段已删, contentHash 暂为空值透传, 定稿后在此补计算
        String contentHash = record.getContentHash();
        // 链上预查: 上次提交成功但本地未回填的中断窗口, 直接取回交易 hash 不重复上链
        String chainTxHash = evidenceSubmitApi.queryChainTxHash(record.getBizType(), record.getEvidenceNo())
                .orElseGet(() -> evidenceSubmitApi.submit(record.getBizType(), record.getEvidenceNo(), contentHash, buildMeta(record)));
        commitSuccess(record, contentHash, chainTxHash);
    }

    /**
     * 事务提交上链结果: 回填 SUCCESS 与 节点后置(业务表冗余)原子生效
     *
     * <p>用编程式事务: 上链为不可回滚的外部调用, 必须先于事务完成;
     * 事务只包本地回填与业务冗余两写。失败由调用方 markFail 计数重试,
     * 重试经链上预查短路不会重复上链; onSuccess 实现仍须幂等(at-least-once)</p>
     *
     * @param record 已上链成功的记录
     * @param contentHash 内容摘要 hash
     * @param chainTxHash 链上交易 hash (伪存证为 null)
     */
    private void commitSuccess(BlockEvidenceDTO record, String contentHash, String chainTxHash) {
        TransactionTemplate transactionTemplate = new TransactionTemplate(transactionManager);
        transactionTemplate.execute(status -> {
            evidenceRepository.updateResult(record.getId(), contentHash, chainTxHash);
            // 回填内存对象使 record 与库内行一致, 节点 onSuccess 可读取链上结果
            record.setContentHash(contentHash);
            record.setChainTxHash(chainTxHash);
            record.setEvidenceState(EvidenceStateEnum.SUCCESS);
            dispatchOnSuccess(record);
            return true;
        });
        log.info("上链存证完成, id : {}, bizType : {}, bizNo : {}, evidenceNo : {}",
                record.getId(), record.getBizType(), record.getBizNo(), record.getEvidenceNo());
    }

    /**
     * 按业务类型路由节点后置处理 (业务表冗余上链信息)
     *
     * @param record 已回填 SUCCESS 的记录
     */
    private void dispatchOnSuccess(BlockEvidenceDTO record) {
        EvidenceBizType bizType = record.getBizType();
        evidenceNodeDispatcher.route(bizType.getEvent()).ifPresentOrElse(
                handler -> handler.onSuccess(record),
                () -> log.warn("节点后置处理无对应 handler(实现类已下线?), event : {}, id : {}", bizType.getEvent(), record.getId()));
    }

    /**
     * 构建上链 meta (追溯定位字段)
     *
     * <p>meta 与 contentHash 是唯一上链内容(原文不上链), 故三件套自包含:
     * 数值码 + 枚举名 + 事件键, 脱离代码字典亦可读; 未知码只落数值不阻断上链</p>
     *
     * @param record 待上链记录
     * @return meta JSON 串
     */
    private String buildMeta(BlockEvidenceDTO record) {
        EvidenceBizType bizType = record.getBizType();
        JSONObject meta = new JSONObject().set("bizType", bizType == null ? null : bizType.getCode());
        if (bizType != null) {
            meta.set("bizNode", bizType.name()).set("event", bizType.getEvent());
        }
        return meta.toString();
    }

    @Override
    public void markFail(Long id, String reason) {
        BlockEvidenceDTO record = evidenceRepository.findById(id);
        boolean reachLimit = record != null && record.getRetryCount() != null
                && record.getRetryCount() + 1 >= BlockchainEvidenceProperties.maxRetry;
        EvidenceStateEnum nextState = reachLimit
                ? EvidenceStateEnum.FAIL
                : EvidenceStateEnum.WAIT;
        evidenceRepository.updateRetry(id, reason, nextState);
    }

    @Override
    public IPage<BlockEvidenceDTO> pageByQuery(EvidenceQuery query) {
        return evidenceRepository.pageByQuery(query);
    }

    /**
     * 生成存证编号 {@code CKC-{yyyyMMdd}-{雪花ID36进制}}
     *
     * <p>日期段人可读; 序号段为雪花 ID 的 36 进制串(双射变换, 唯一性无损, 可反解回数字),
     * 较十进制 19 位缩至约 12 位, 与 {@code EvidenceFacadeImpl} 落同一列同规则</p>
     *
     * @return 存证编号
     */
    private String generateEvidenceNo() {
        return StrUtil.format("{}-{}-{}", EVIDENCE_NO_PREFIX,
                DateUtil.format(LocalDateTime.now(), "yyyyMMdd"),
                Long.toString(SnowflakeGenerator.getSnowflakeId(), Character.MAX_RADIX));
    }
}
