package com.newzkl.platform.plugin.blockchain.action.job;

import com.newzkl.platform.plugin.blockchain.domain.EvidenceDomain;
import com.newzkl.platform.plugin.blockchain.model.dto.BlockEvidenceDTO;
import com.newzkl.platform.base.common.ddd.model.enums.blockchain.BlockchainEnum.BizType;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InOrder;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.List;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.inOrder;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

/**
 * {@code BlockchainEvidenceJob} 行为测试
 *
 * <p>纯 JUnit 5 + Mockito, 不启动 Spring 容器; 任务只做双段扫描派发:
 * 先扣费段(扫 WAIT, CAS 推进 CHAINING 并扣费) 后上链段(扫 CHAINING → process),
 * 上链失败 markFail 计数重试且不中断本轮</p>
 *
 * @author noah
 */
@ExtendWith(MockitoExtension.class)
@DisplayName("上链定时任务: 扣费段+上链段双段派发, 单条失败 markFail 不中断")
class BlockchainEvidenceJobTest {

    @Mock
    private EvidenceDomain evidenceDomain;

    @InjectMocks
    private BlockchainEvidenceJob job;

    /**
     * 构造一条存证记录
     */
    private BlockEvidenceDTO record(long id) {
        BlockEvidenceDTO record = new BlockEvidenceDTO();
        record.setId(id);
        record.setBizType(BizType.GOODS_AUDIT);
        record.setBizNo("9527");
        return record;
    }

    @Test
    @DisplayName("任务闭环: 先扣费段后上链段, CHAINING 记录逐条派发 process")
    void job_dispatchesEachChainingRecord() {
        BlockEvidenceDTO r1 = record(1L);
        BlockEvidenceDTO r2 = record(2L);
        when(evidenceDomain.listChaining(100)).thenReturn(List.of(r1, r2));
        when(evidenceDomain.process(r1)).thenReturn(true);
        when(evidenceDomain.process(r2)).thenReturn(true);

        job.blockchainEvidence();

        InOrder inOrder = inOrder(evidenceDomain);
        inOrder.verify(evidenceDomain).chargeWaiting(100);
        inOrder.verify(evidenceDomain).listChaining(100);
        inOrder.verify(evidenceDomain).process(r1);
        inOrder.verify(evidenceDomain).process(r2);
        verify(evidenceDomain, never()).markFail(any(), anyString());
    }

    @Test
    @DisplayName("process 返回 false(其它实例锁定中): 不计成功也不 markFail")
    void job_processSkippedByLock_noMarkFail() {
        BlockEvidenceDTO record = record(1L);
        when(evidenceDomain.listChaining(100)).thenReturn(List.of(record));
        when(evidenceDomain.process(record)).thenReturn(false);

        job.blockchainEvidence();

        verify(evidenceDomain).process(record);
        verify(evidenceDomain, never()).markFail(any(), anyString());
    }

    @Test
    @DisplayName("process 返回 false(失败或其它实例锁定): 不中断本轮, 继续后续记录, 任务侧不 markFail")
    void job_processFalse_continuesWithoutMarkFail() {
        BlockEvidenceDTO failed = record(9L);
        BlockEvidenceDTO next = record(10L);
        when(evidenceDomain.listChaining(100)).thenReturn(List.of(failed, next));
        when(evidenceDomain.process(failed)).thenReturn(false);
        when(evidenceDomain.process(next)).thenReturn(true);

        job.blockchainEvidence();

        verify(evidenceDomain).process(next);
        verify(evidenceDomain, never()).markFail(any(), anyString());
    }

    @Test
    @DisplayName("无记录: 两段均空转, 不触发任何处理")
    void job_noRecords_noop() {
        when(evidenceDomain.listChaining(100)).thenReturn(List.of());

        job.blockchainEvidence();

        verify(evidenceDomain).chargeWaiting(100);
        verify(evidenceDomain, never()).process(any());
    }
}
