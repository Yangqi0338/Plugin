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
 * <p>单任务闭环: 扫 WAIT → 逐条调 {@code EvidenceDomain.process}
 * (分布式锁/链上预查/预扣费/上链/事务提交编排在其内部)。
 * 单条失败不中断本轮, markFail 计数重试, 超限置 FAIL 人工介入</p>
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
        List<BlockEvidenceDTO> waiting = evidenceDomain.listWaiting(BlockchainEvidenceProperties.batchSize);
        int success = 0;
        for (BlockEvidenceDTO record : waiting) {
            try {
                if (evidenceDomain.process(record)) {
                    success++;
                }
            } catch (Exception e) {
                log.error("上链存证失败, id : {}, bizType : {}, bizNo : {}",
                        record.getId(), record.getBizType(), record.getBizNo(), e);
                evidenceDomain.markFail(record.getId(), e.getMessage());
            }
        }
        log.info("blockchainEvidence 完成 上链 {}/{}", success, waiting.size());
    }
}
