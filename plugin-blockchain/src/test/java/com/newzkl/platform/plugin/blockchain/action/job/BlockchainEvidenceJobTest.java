package com.newzkl.platform.plugin.blockchain.action.job;

import com.newzkl.platform.plugin.blockchain.domain.EvidenceDomain;
import com.newzkl.platform.plugin.blockchain.model.dto.BlockEvidenceDTO;
import com.newzkl.platform.plugin.blockchain.model.enums.EvidenceBizType;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.redisson.api.RLock;
import org.redisson.api.RedissonClient;

import java.util.List;
import java.util.concurrent.TimeUnit;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

/**
 * {@code BlockchainEvidenceJob} 行为测试
 *
 * <p>纯 JUnit 5 + Mockito, 不启动 Spring 容器; 单任务闭环:
 * 扫 WAIT → 按 业务类型:业务编号 加分布式锁 → 预查上链 → 事务提交</p>
 *
 * @author noah
 */
@ExtendWith(MockitoExtension.class)
@DisplayName("上链定时任务: 分布式锁防重复处理, 单条失败不中断")
class BlockchainEvidenceJobTest {

    @Mock
    private EvidenceDomain evidenceDomain;

    @Mock
    private RedissonClient redissonClient;

    @Mock
    private RLock lock;

    @InjectMocks
    private BlockchainEvidenceJob job;

    /**
     * 构造一条待上链记录并打通抢锁
     */
    private BlockEvidenceDTO lockableRecord(long id) {
        BlockEvidenceDTO record = new BlockEvidenceDTO();
        record.setId(id);
        record.setBizType(EvidenceBizType.GOODS_AUDIT);
        record.setBizNo("9527");
        when(redissonClient.getLock("blockchain:evidence:GOODS_AUDIT:9527")).thenReturn(lock);
        when(lock.isLocked()).thenReturn(true);
        when(lock.isHeldByCurrentThread()).thenReturn(true);
        return record;
    }

    @Test
    @DisplayName("任务闭环: WAIT 记录逐条抢锁后处理, 锁键为 业务类型:业务编号")
    void job_locksByBizTypeAndBizNo_thenProcesses() throws InterruptedException {
        BlockEvidenceDTO r1 = lockableRecord(1L);
        BlockEvidenceDTO r2 = lockableRecord(2L);
        when(evidenceDomain.listWaiting(100)).thenReturn(List.of(r1, r2));
        when(lock.tryLock(0, 60, TimeUnit.SECONDS)).thenReturn(true);

        job.blockchainEvidence();

        verify(evidenceDomain).process(r1);
        verify(evidenceDomain).process(r2);
        verify(evidenceDomain, never()).markFail(any(), anyString());
        verify(lock, org.mockito.Mockito.times(2)).unlock();
    }

    @Test
    @DisplayName("抢锁失败(其它实例处理中): 跳过不处理")
    void job_lockLost_skipsRecord() throws InterruptedException {
        BlockEvidenceDTO record = new BlockEvidenceDTO();
        record.setId(1L);
        record.setBizType(EvidenceBizType.GOODS_AUDIT);
        record.setBizNo("9527");
        when(redissonClient.getLock("blockchain:evidence:GOODS_AUDIT:9527")).thenReturn(lock);
        when(evidenceDomain.listWaiting(100)).thenReturn(List.of(record));
        when(lock.tryLock(0, 60, TimeUnit.SECONDS)).thenReturn(false);

        job.blockchainEvidence();

        verify(evidenceDomain, never()).process(any());
        verify(lock, never()).unlock();
    }

    @Test
    @DisplayName("处理失败: markFail 计数重试并释放锁, 不中断本轮后续记录")
    void job_processFails_marksFailUnlocksAndContinues() throws InterruptedException {
        BlockEvidenceDTO failed = lockableRecord(9L);
        BlockEvidenceDTO next = lockableRecord(10L);
        when(evidenceDomain.listWaiting(100)).thenReturn(List.of(failed, next));
        when(lock.tryLock(0, 60, TimeUnit.SECONDS)).thenReturn(true);
        doThrow(new IllegalStateException("chain down")).when(evidenceDomain).process(failed);

        job.blockchainEvidence();

        verify(evidenceDomain).markFail(eq(9L), anyString());
        verify(evidenceDomain).process(next);
        // 两条记录共用同一个 lock mock, 各释放一次
        verify(lock, org.mockito.Mockito.times(2)).unlock();
    }

    @Test
    @DisplayName("无待处理记录: 不触发任何处理")
    void job_noRecords_noop() {
        when(evidenceDomain.listWaiting(100)).thenReturn(List.of());

        job.blockchainEvidence();

        verify(evidenceDomain, never()).process(any());
        verify(redissonClient, never()).getLock(anyString());
    }
}
