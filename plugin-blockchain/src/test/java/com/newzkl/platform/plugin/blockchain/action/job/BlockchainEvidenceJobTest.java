package com.newzkl.platform.plugin.blockchain.action.job;

import com.newzkl.platform.plugin.blockchain.domain.EvidenceDomain;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InOrder;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import static org.mockito.Mockito.inOrder;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;

/**
 * {@code BlockchainEvidenceJob} 行为测试
 *
 * <p>纯 JUnit 5 + Mockito, 不启动 Spring 容器; 任务只做双段顺序派发:
 * 先扣次段(扫 WAIT, CAS 推进 CHAINING 并扣次数) 后上链段(扫 CHAINING 逐条提交),
 * 单条失败由领域侧 markFail 计数重试且不中断本轮</p>
 *
 * @author noah
 */
@ExtendWith(MockitoExtension.class)
@DisplayName("上链定时任务: 扣次段+上链段双段顺序派发")
class BlockchainEvidenceJobTest {

    @Mock
    private EvidenceDomain evidenceDomain;

    @InjectMocks
    private BlockchainEvidenceJob job;

    @Test
    @DisplayName("任务闭环: 先扣次段后上链段, 顺序固定")
    void job_dispatchesChargeThenOnChain() {
        job.blockchainEvidence();

        InOrder inOrder = inOrder(evidenceDomain);
        inOrder.verify(evidenceDomain).processCharge();
        inOrder.verify(evidenceDomain).processOnChain();
    }

    @Test
    @DisplayName("任务重复执行: 每轮双段均全量派发")
    void job_repeatRun_dispatchesEveryRound() {
        job.blockchainEvidence();
        job.blockchainEvidence();

        verify(evidenceDomain, times(2)).processCharge();
        verify(evidenceDomain, times(2)).processOnChain();
    }
}
