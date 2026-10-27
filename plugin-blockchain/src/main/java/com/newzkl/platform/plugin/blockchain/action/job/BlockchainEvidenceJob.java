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
 * <p>单条失败不中断本轮, markFail 计数重试, 超限置 FAIL 人工介入</p>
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
