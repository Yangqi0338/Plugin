package com.newzkl.platform.plugin.blockchain.action.job;

import com.newzkl.platform.plugin.blockchain.domain.EvidenceDomain;
import com.newzkl.platform.plugin.blockchain.infrastructure.config.BlockchainEvidenceProperties;
import com.newzkl.platform.plugin.blockchain.model.dto.BlockEvidenceDTO;
import com.xxl.job.core.handler.annotation.XxlJob;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;

import java.util.List;

/**
 * 上链存证定时任务
 *
 * <p>两阶段串行批处理: 阶段 1 扫 WAIT 记录上链, 成功即做节点后置处理(快速路径);
 * 阶段 2 扫 SUCCESS 记录补后置(重试路径, 覆盖上次失败/遗漏)。单条失败不中断本轮。
 * XxlJob 控制台注册任务名 {@code blockchainEvidence}(频率建议 1 分钟)</p>
 *
 * @author noah
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class BlockchainEvidenceJob {

    private final EvidenceDomain evidenceDomain;

    /**
     * 两阶段执行: 上链 + 后置处理
     */
    @XxlJob("blockchainEvidence")
    public void blockchainEvidence() {
        List<BlockEvidenceDTO> waiting = evidenceDomain.listWaiting(BlockchainEvidenceProperties.batchSize);
        int submitted = 0;
        for (BlockEvidenceDTO record : waiting) {
            if (submitThenPost(record)) {
                submitted++;
            }
        }

        List<BlockEvidenceDTO> posted = evidenceDomain.listPosted(BlockchainEvidenceProperties.batchSize);
        int postedOk = 0;
        for (BlockEvidenceDTO record : posted) {
            if (post(record)) {
                postedOk++;
            }
        }
        log.info("blockchainEvidence 完成 上链 {}/{}, 后置 {}/{}",
                submitted, waiting.size(), postedOk, posted.size());
    }

    /**
     * 提交单条存证, 成功即后置处理
     *
     * @param record 待上链记录
     * @return 上链且后置是否全部成功
     */
    private boolean submitThenPost(BlockEvidenceDTO record) {
        try {
            evidenceDomain.submitEvidence(record);
        } catch (Exception e) {
            log.error("上链存证失败, id : {}, bizType : {}, bizNo : {}",
                    record.getId(), record.getBizType(), record.getBizNo(), e);
            evidenceDomain.markFail(record.getId(), e.getMessage(), BlockchainEvidenceProperties.maxRetry);
            return false;
        }
        return post(record);
    }

    /**
     * 节点后置处理, 失败落后置重试
     *
     * @param record 已上链记录
     * @return 是否成功
     */
    private boolean post(BlockEvidenceDTO record) {
        try {
            evidenceDomain.postProcess(record);
            return true;
        } catch (Exception e) {
            log.error("节点后置处理失败, id : {}, bizType : {}, bizNo : {}",
                    record.getId(), record.getBizType(), record.getBizNo(), e);
            evidenceDomain.markPostFail(record.getId(), e.getMessage(), BlockchainEvidenceProperties.maxRetry);
            return false;
        }
    }
}
