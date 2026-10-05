package com.newzkl.platform.plugin.blockchain.domain.impl;

import cn.hutool.core.date.DateUtil;
import cn.hutool.core.util.StrUtil;
import cn.hutool.crypto.SecureUtil;
import cn.hutool.json.JSONObject;
import com.newzkl.platform.base.common.core.utils.generator.SnowflakeGenerator;
import com.newzkl.platform.plugin.blockchain.domain.EvidenceDomain;
import com.newzkl.platform.plugin.blockchain.domain.EvidenceRepository;
import com.newzkl.platform.plugin.blockchain.domain.adapt.api.EvidenceSubmitApi;
import com.newzkl.platform.plugin.blockchain.model.dto.BlockEvidenceDTO;
import com.newzkl.platform.plugin.blockchain.model.enums.EvidenceBizType;
import com.newzkl.platform.plugin.blockchain.model.enums.EvidenceStateEnum;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.dao.DuplicateKeyException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.List;

/**
 * 知链存证领域实现
 *
 * <p>编排持久化端口与存证提交端口: 发送侧幂等落库、任务侧回填式存证、失败重试推进。
 * 存证编号在落库时即由雪花算法生成, WAIT 记录起即可对外追溯, 上链成功仅回填 hash/交易 hash</p>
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

    /**
     * 发送前幂等落一条待上链记录
     *
     * <p>查重与插入两步, 事务保证一致性; 并发下唯一索引兜底;
     * 存证编号落库时即生成(雪花算法), 与上链成败解耦</p>
     */
    @Transactional
    @Override
    public boolean preEvidence(BlockEvidenceDTO record) {
        if (StrUtil.isEmpty(record.getEvidenceState())) {
            record.setEvidenceState(EvidenceStateEnum.WAIT.getCode());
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
        return evidenceRepository.listByState(EvidenceStateEnum.WAIT.getCode(), limit);
    }

    @Override
    public List<BlockEvidenceDTO> listPosted(int limit) {
        return evidenceRepository.listByState(EvidenceStateEnum.SUCCESS.getCode(), limit);
    }

    @Override
    public void submitEvidence(BlockEvidenceDTO record) {
        String contentHash = SecureUtil.sha256(StrUtil.nullToEmpty(record.getContent()));
        String chainTxHash = evidenceSubmitApi.submit(record.getBizNo(), contentHash, buildMeta(record));
        evidenceRepository.updateResult(record.getId(), contentHash, chainTxHash);
        log.info("上链存证成功, id : {}, bizType : {}, bizNo : {}, evidenceNo : {}",
                record.getId(), record.getBizType(), record.getBizNo(), record.getEvidenceNo());
    }

    @Override
    public void postProcess(BlockEvidenceDTO record) {
        EvidenceBizType bizType = EvidenceBizType.of(record.getBizType());
        if (bizType == null) {
            log.warn("节点后置处理未知 bizType(脏数据?), bizType : {}, id : {}",
                    record.getBizType(), record.getId());
        } else {
            evidenceNodeDispatcher.route(bizType.getEvent()).ifPresentOrElse(
                    handler -> handler.onSuccess(record),
                    () -> log.warn("节点后置处理无对应 handler(实现类已下线?), event : {}, id : {}",
                            bizType.getEvent(), record.getId()));
        }
        evidenceRepository.updateState(record.getId(), EvidenceStateEnum.DONE.getCode());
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
        JSONObject meta = new JSONObject().set("bizType", record.getBizType());
        EvidenceBizType bizType = EvidenceBizType.of(record.getBizType());
        if (bizType != null) {
            meta.set("bizNode", bizType.name()).set("event", bizType.getEvent());
        }
        return meta.toString();
    }

    @Override
    public void markFail(Long id, String reason, int maxRetry) {
        advanceRetry(id, reason, maxRetry,
                EvidenceStateEnum.WAIT.getCode(), EvidenceStateEnum.FAIL.getCode());
    }

    @Override
    public void markPostFail(Long id, String reason, int maxRetry) {
        advanceRetry(id, reason, maxRetry,
                EvidenceStateEnum.SUCCESS.getCode(), EvidenceStateEnum.POST_FAIL.getCode());
    }

    /**
     * 重试推进公共流程
     *
     * @param id         记录 id
     * @param reason     失败原因
     * @param maxRetry   重试上限
     * @param retryState 未达上限的续待状态 (WAIT / SUCCESS)
     * @param failState  达到上限的终态 (FAIL / POST_FAIL)
     */
    private void advanceRetry(Long id, String reason, int maxRetry, String retryState, String failState) {
        BlockEvidenceDTO record = evidenceRepository.findById(id);
        boolean reachLimit = record != null && record.getRetryCount() != null
                && record.getRetryCount() + 1 >= maxRetry;
        String nextState = reachLimit ? failState : retryState;
        evidenceRepository.updateRetry(id, reason, nextState);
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
