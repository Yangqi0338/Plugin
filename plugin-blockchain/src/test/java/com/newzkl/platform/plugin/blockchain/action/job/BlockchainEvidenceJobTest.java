package com.newzkl.platform.plugin.blockchain.action.job;

import com.newzkl.platform.plugin.blockchain.domain.EvidenceDomain;
import com.newzkl.platform.plugin.blockchain.model.dto.BlockEvidenceDTO;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.List;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyInt;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

/**
 * {@code BlockchainEvidenceJob} 行为测试
 *
 * <p>纯 JUnit 5 + Mockito, 不启动 Spring 容器</p>
 *
 * @author noah
 */
@ExtendWith(MockitoExtension.class)
@DisplayName("上链定时任务: 两阶段(上链+后置) 串行批处理, 单条失败不中断")
class BlockchainEvidenceJobTest {

    @Mock
    private EvidenceDomain evidenceDomain;

    @InjectMocks
    private BlockchainEvidenceJob job;

    @Test
    @DisplayName("阶段1: WAIT 记录逐条上链, 成功即后置处理")
    void job_submitsEachWaitingRecordThenPosts() {
        BlockEvidenceDTO r1 = new BlockEvidenceDTO();
        r1.setId(1L);
        BlockEvidenceDTO r2 = new BlockEvidenceDTO();
        r2.setId(2L);
        when(evidenceDomain.listWaiting(100)).thenReturn(List.of(r1, r2));
        when(evidenceDomain.listPosted(100)).thenReturn(List.of());

        job.blockchainEvidence();

        verify(evidenceDomain).submitEvidence(r1);
        verify(evidenceDomain).submitEvidence(r2);
        verify(evidenceDomain).postProcess(r1);
        verify(evidenceDomain).postProcess(r2);
        verify(evidenceDomain, never()).markFail(any(), anyString(), anyInt());
        verify(evidenceDomain, never()).markPostFail(any(), anyString(), anyInt());
    }

    @Test
    @DisplayName("上链失败: 落失败原因进重试, 不做后置处理且不中断本轮")
    void job_submitFails_marksFailAndSkipsPost() {
        BlockEvidenceDTO record = new BlockEvidenceDTO();
        record.setId(9L);
        when(evidenceDomain.listWaiting(100)).thenReturn(List.of(record));
        when(evidenceDomain.listPosted(100)).thenReturn(List.of());
        doThrow(new IllegalStateException("chain down")).when(evidenceDomain).submitEvidence(record);

        job.blockchainEvidence();

        verify(evidenceDomain).markFail(eq(9L), anyString(), eq(5));
        verify(evidenceDomain, never()).postProcess(any());
    }

    @Test
    @DisplayName("后置处理失败: 落后置重试, 不影响本轮后续记录")
    void job_postFails_marksPostFail() {
        BlockEvidenceDTO record = new BlockEvidenceDTO();
        record.setId(9L);
        when(evidenceDomain.listWaiting(100)).thenReturn(List.of());
        when(evidenceDomain.listPosted(100)).thenReturn(List.of(record));
        doThrow(new IllegalStateException("mq down")).when(evidenceDomain).postProcess(record);

        job.blockchainEvidence();

        verify(evidenceDomain).markPostFail(eq(9L), anyString(), eq(5));
    }

    @Test
    @DisplayName("阶段2: 扫 SUCCESS 记录补后置处理(重试路径)")
    void job_scansPostedRecords_forPostRetry() {
        BlockEvidenceDTO r1 = new BlockEvidenceDTO();
        r1.setId(3L);
        BlockEvidenceDTO r2 = new BlockEvidenceDTO();
        r2.setId(4L);
        when(evidenceDomain.listWaiting(100)).thenReturn(List.of());
        when(evidenceDomain.listPosted(100)).thenReturn(List.of(r1, r2));

        job.blockchainEvidence();

        verify(evidenceDomain).postProcess(r1);
        verify(evidenceDomain).postProcess(r2);
        verify(evidenceDomain, never()).submitEvidence(any());
    }

    @Test
    @DisplayName("无待处理记录: 不触发任何提交与后置")
    void job_noRecords_noop() {
        when(evidenceDomain.listWaiting(100)).thenReturn(List.of());
        when(evidenceDomain.listPosted(100)).thenReturn(List.of());

        job.blockchainEvidence();

        verify(evidenceDomain, never()).submitEvidence(any());
        verify(evidenceDomain, never()).postProcess(any());
    }
}
