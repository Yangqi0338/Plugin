package com.newzkl.platform.plugin.blockchain.action.job;

import com.newzkl.platform.plugin.blockchain.domain.EvidenceDomain;
import com.newzkl.platform.plugin.blockchain.config.BlockchainEvidenceProperties;
import com.newzkl.platform.plugin.blockchain.model.dto.BlockEvidenceDTO;
import com.xxl.job.core.handler.annotation.XxlJob;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;

/**
 * 上链存证定时任务
 * @author noah
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class BlockchainEvidenceJob {

    private final EvidenceDomain evidenceDomain;

    /**
     * 上链存证任务: 先扣费段扫待处理记录推进上链中, 再上链段扫上链中记录逐条提交
     */
    @XxlJob("blockchainEvidence")
    public void blockchainEvidence() {
        long start = System.currentTimeMillis();
        int charged = evidenceDomain.processCharge();
        int chained = evidenceDomain.processOnChain();
        log.info("上链存证任务完成, 扣费段 {} 条, 上链段 {} 条, 耗时 {} ms",
                charged, chained, System.currentTimeMillis() - start);
    }
}
