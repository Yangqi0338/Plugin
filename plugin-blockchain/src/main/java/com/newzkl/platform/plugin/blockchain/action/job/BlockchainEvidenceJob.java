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
     * 上链存证任务: 先扣费段扫待处理记录推进上链中, 再上链段扫上链中记录逐条提交
     */
    @XxlJob("blockchainEvidence")
    public void blockchainEvidence() {
        evidenceDomain.processCharge();
        evidenceDomain.processOnChain();
    }
}
