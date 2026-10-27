package com.newzkl.platform.plugin.blockchain.action.job;

import com.newzkl.platform.plugin.blockchain.domain.EvidenceDomain;
import com.newzkl.platform.plugin.blockchain.config.BlockchainEvidenceProperties;
import com.newzkl.platform.plugin.blockchain.model.dto.BlockEvidenceDTO;
import com.xxl.job.core.handler.annotation.XxlJob;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;

import java.util.List;

/**
 * 上链存证定时任务
 *
 * <p>单任务双段闭环: 扣费段(扫 WAIT, CAS 推进 CHAINING 并扣链账户费用, 余额不足置 FAIL)
 * → 上链段(扫 CHAINING, 逐条调 {@code EvidenceDomain.process}: 分布式锁/链上预查/上链/
 * 事务提交/失败 markFail 计数重试全在其内部, 任务侧纯派发)。</p>
 *
 * @author noah
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class BlockchainEvidenceJob {

    private final EvidenceDomain evidenceDomain;

    /**
     * 上链存证任务
     */
    @XxlJob("blockchainEvidence")
    public void blockchainEvidence() {
        int charged = evidenceDomain.chargeWaiting(BlockchainEvidenceProperties.batchSize);
        List<BlockEvidenceDTO> chaining = evidenceDomain.listChaining(BlockchainEvidenceProperties.batchSize);
        int success = 0;
        for (BlockEvidenceDTO record : chaining) {
            // 失败处理(日志+markFail)内聚在 process 内部, 任务侧纯派发
            if (evidenceDomain.process(record)) {
                success++;
            }
        }
        log.info("blockchainEvidence 完成 扣费 {}/{}, 上链 {}/{}", charged, BlockchainEvidenceProperties.batchSize, success, chaining.size());
    }
}
