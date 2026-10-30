package com.newzkl.platform.plugin.blockchain.action.job;

import com.newzkl.platform.plugin.blockchain.domain.EvidenceDomain;
import com.newzkl.platform.plugin.blockchain.config.BlockchainEvidenceProperties;
import com.newzkl.platform.plugin.blockchain.model.dto.BlockEvidenceDTO;
import com.xxl.job.core.handler.annotation.XxlJob;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

/**
 * 上链存证定时任务
 *
 * <p>单条失败不中断本轮, 领域侧 markFail 计数重试, 超限置 FAIL 终态退款</p>
 *
 * @author noah
 */
@Component
@RequiredArgsConstructor
public class BlockchainEvidenceJob {

    private final EvidenceDomain evidenceDomain;

    /**
     * 上链存证任务: 先扣费段后上链段
     *
     * <p>扣费段扫待处理记录推进到上链中(解析费用 → CAS → 扣费);
     * 上链段扫上链中记录逐条提交, 成败由领域侧记账与重试</p>
     */
    @XxlJob("blockchainEvidence")
    public void blockchainEvidence() {
        evidenceDomain.chargeWaiting(BlockchainEvidenceProperties.batchSize);
        for (BlockEvidenceDTO record : evidenceDomain.listChaining(BlockchainEvidenceProperties.batchSize)) {
            evidenceDomain.process(record);
        }
    }
}
