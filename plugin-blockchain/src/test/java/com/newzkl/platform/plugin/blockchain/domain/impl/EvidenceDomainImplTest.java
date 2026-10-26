package com.newzkl.platform.plugin.blockchain.domain.impl;

import com.newzkl.platform.plugin.blockchain.domain.adapt.repository.EvidenceRepository;
import com.newzkl.platform.plugin.blockchain.domain.adapt.api.ChainAccountApi;
import com.newzkl.platform.plugin.blockchain.domain.adapt.api.EvidenceSubmitApi;
import com.newzkl.platform.plugin.blockchain.domain.adapt.api.BlockchainConfigApi;
import com.newzkl.platform.plugin.blockchain.domain.adapt.handler.EvidenceNodeHandler;
import com.newzkl.platform.plugin.blockchain.facade.model.BlockchainConfigVO;
import com.newzkl.platform.plugin.blockchain.model.dto.BlockEvidenceDTO;
import com.newzkl.platform.plugin.blockchain.model.enums.EvidenceBizType;
import com.newzkl.platform.base.common.core.model.enums.EvidenceStateEnum;
import com.newzkl.platform.plugin.blockchain.model.query.EvidenceQuery;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.redisson.api.RLock;
import org.redisson.api.RedissonClient;
import org.springframework.dao.DuplicateKeyException;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.TransactionDefinition;
import org.springframework.transaction.TransactionStatus;
import org.springframework.transaction.support.TransactionTemplate;

import java.util.Optional;
import java.util.concurrent.TimeUnit;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyInt;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

/**
 * {@code EvidenceDomainImpl} 行为测试
 *
 * <p>纯 JUnit 5 + Mockito, 不启动 Spring 容器, 不连数据库;
 * 事务用空实现 TransactionManager, 只验证事务内动作的编排顺序;
 * 预扣费用例覆盖 扣费成功上链 / 余额不足终态失败 / 提交失败返还</p>
 *
 * @author noah
 */
@ExtendWith(MockitoExtension.class)
@DisplayName("存证领域: 幂等落库 + 预查上链 + 预扣费 + 事务提交 + 失败重试")
class EvidenceDomainImplTest {

    private static final String FAIL_REASON_INSUFFICIENT = "上链失败: 费用不足, 请充值后重试";

    @Mock
    private EvidenceRepository evidenceRepository;

    @Mock
    private EvidenceSubmitApi evidenceSubmitApi;

    @Mock
    private EvidenceNodeDispatcher evidenceNodeDispatcher;

    @Mock
    private EvidenceNodeHandler evidenceNodeHandler;

    @Mock
    private BlockchainConfigApi blockchainConfigApi;

    @Mock
    private ChainAccountApi chainAccountApi;

    @Mock
    private RedissonClient redissonClient;

    @Mock
    private RLock rLock;

    private EvidenceDomainImpl evidenceDomain;

    @BeforeEach
    void setUp() {
        // 空实现事务管理器: getTransaction 返回新事务状态, commit/rollback 空操作
        PlatformTransactionManager noopTxManager = new PlatformTransactionManager() {
            @Override
            public TransactionStatus getTransaction(TransactionDefinition definition) {
                return new org.springframework.transaction.support.SimpleTransactionStatus();
            }

            @Override
            public void commit(TransactionStatus status) {
            }

            @Override
            public void rollback(TransactionStatus status) {
            }
        };
        evidenceDomain = new EvidenceDomainImpl(evidenceRepository, evidenceSubmitApi,
                evidenceNodeDispatcher, blockchainConfigApi, chainAccountApi, redissonClient, noopTxManager);
    }

    /**
     * 构造一条待上链记录
     */
    private BlockEvidenceDTO waitingRecord() {
        BlockEvidenceDTO record = new BlockEvidenceDTO();
        record.setId(100L);
        record.setBizType(EvidenceBizType.GOODS_AUDIT);
        record.setBizNo("9527");
        record.setEvidenceNo("CKC-20261006-1a2b3c");
        record.setEvidenceState(EvidenceStateEnum.WAIT);
        record.setRetryCount(0);
        return record;
    }

    /**
     * 桩抢锁成功 (process 内部按 业务类型:业务编号 加分布式锁, finally 持锁校验通过释放)
     */
    private void stubLockAcquired() {
        when(redissonClient.getLock(anyString())).thenReturn(rLock);
        try {
            when(rLock.tryLock(eq(0L), eq(60L), any(TimeUnit.class))).thenReturn(true);
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            throw new IllegalStateException("stub tryLock interrupted", e);
        }
        when(rLock.isLocked()).thenReturn(true);
        when(rLock.isHeldByCurrentThread()).thenReturn(true);
    }

    /**
     * 桩平台配置为免费上链 (受控场景但未配置价格)
     */
    private void stubFreeConfig() {
        stubLockAcquired();
        when(blockchainConfigApi.queryConfig()).thenReturn(new BlockchainConfigVO());
    }

    /**
     * 桩平台配置为收费上链 (受控场景 + 单价 100 分)
     */
    private void stubChargedConfig() {
        stubLockAcquired();
        BlockchainConfigVO config = new BlockchainConfigVO();
        config.setChainPrice(100L);
        when(blockchainConfigApi.queryConfig()).thenReturn(config);
    }

    @Test
    @DisplayName("preEvidence: 首次落库返回 true, 存证编号落库即生成")
    void preEvidence_firstInsert_returnsTrue() {
        BlockEvidenceDTO record = waitingRecord();
        record.setEvidenceNo(null);
        when(evidenceRepository.findByBizTypeAndBizNo(EvidenceBizType.GOODS_AUDIT, "9527"))
                .thenReturn(null);
        when(evidenceRepository.create(any(BlockEvidenceDTO.class))).thenReturn(1L);

        boolean inserted = evidenceDomain.preEvidence(record);

        assertTrue(inserted);
        assertEquals(EvidenceStateEnum.WAIT, record.getEvidenceState());
        String evidenceNo = record.getEvidenceNo();
        assertNotNull(evidenceNo);
        assertTrue(evidenceNo.matches("CKC-\\d{8}-[0-9a-z]{1,13}"), "编号格式应为 CKC-{yyyyMMdd}-{雪花ID36进制} : " + evidenceNo);
        verify(evidenceRepository).create(record);
    }

    @Test
    @DisplayName("preEvidence: (bizType,bizNo) 已存在返回 false 且不重复插入")
    void preEvidence_alreadyExists_returnsFalseAndSkips() {
        BlockEvidenceDTO record = waitingRecord();
        when(evidenceRepository.findByBizTypeAndBizNo(EvidenceBizType.GOODS_AUDIT, "9527"))
                .thenReturn(new BlockEvidenceDTO());

        boolean inserted = evidenceDomain.preEvidence(record);

        assertFalse(inserted);
        verify(evidenceRepository, never()).create(any());
    }

    @Test
    @DisplayName("preEvidence: 并发唯一键冲突视为已存在, 返回 false 不阻断")
    void preEvidence_duplicateKey_race_returnsFalse() {
        BlockEvidenceDTO record = waitingRecord();
        when(evidenceRepository.findByBizTypeAndBizNo(EvidenceBizType.GOODS_AUDIT, "9527"))
                .thenReturn(null);
        when(evidenceRepository.create(any(BlockEvidenceDTO.class)))
                .thenThrow(new DuplicateKeyException("uk_biz_type_biz_no"));

        boolean inserted = evidenceDomain.preEvidence(record);

        assertFalse(inserted);
    }

    @Test
    @DisplayName("preEvidence: 其他插入异常上抛, 由发送侧阻断")
    void preEvidence_otherError_propagates() {
        BlockEvidenceDTO record = waitingRecord();
        when(evidenceRepository.findByBizTypeAndBizNo(EvidenceBizType.GOODS_AUDIT, "9527"))
                .thenReturn(null);
        when(evidenceRepository.create(any(BlockEvidenceDTO.class)))
                .thenThrow(new IllegalStateException("db down"));

        assertThrows(IllegalStateException.class, () -> evidenceDomain.preEvidence(record));
    }

    @Test
    @DisplayName("process: 链上预查不存在才提交, 以 evidenceNo 为链侧幂等键")
    void process_notOnChain_submitsThenCommits() {
        BlockEvidenceDTO record = waitingRecord();
        stubFreeConfig();
        when(evidenceSubmitApi.queryChainTxHash(EvidenceBizType.GOODS_AUDIT, "CKC-20261006-1a2b3c")).thenReturn(Optional.empty());
        when(evidenceSubmitApi.submit(eq(EvidenceBizType.GOODS_AUDIT), eq("CKC-20261006-1a2b3c"), eq("preset-hash"), anyString()))
                .thenReturn("tx-abc");
        record.setContentHash("preset-hash");

        evidenceDomain.process(record);

        ArgumentCaptor<String> metaCaptor = ArgumentCaptor.forClass(String.class);
        verify(evidenceSubmitApi).submit(eq(EvidenceBizType.GOODS_AUDIT), eq("CKC-20261006-1a2b3c"), eq("preset-hash"), metaCaptor.capture());
        assertTrue(metaCaptor.getValue().contains("\"bizType\":1"));
        assertTrue(metaCaptor.getValue().contains("\"bizNode\":\"GOODS_AUDIT\""));
        assertTrue(metaCaptor.getValue().contains("\"event\":\"goods:spu:audit:pass\""));

        // 事务提交: 回填 SUCCESS(重试清零) + 节点后置业务冗余
        verify(evidenceRepository).updateResult(eq(100L), eq("preset-hash"), eq("tx-abc"));
        // 未配置价格 = 免费上链, 不动账
        verify(chainAccountApi, never()).deductFee(anyLong(), anyInt(), anyLong(), anyString(), anyString());
    }

    @Test
    @DisplayName("process: 链上已存在(中断窗口)直接取回交易 hash, 不重复上链")
    void process_alreadyOnChain_skipsSubmit() {
        BlockEvidenceDTO record = waitingRecord();
        record.setContentHash("preset-hash");
        stubFreeConfig();
        when(evidenceSubmitApi.queryChainTxHash(EvidenceBizType.GOODS_AUDIT, "CKC-20261006-1a2b3c"))
                .thenReturn(Optional.of("tx-abc"));

        evidenceDomain.process(record);

        verify(evidenceSubmitApi, never()).submit(any(), anyString(), anyString(), anyString());
        verify(evidenceRepository).updateResult(eq(100L), eq("preset-hash"), eq("tx-abc"));
    }

    @Test
    @DisplayName("process: 受控收费场景先预扣链账户费用再上链, 成功不返还")
    void process_charged_deductsThenSubmits() {
        BlockEvidenceDTO record = waitingRecord();
        record.setContentHash("preset-hash");
        record.setAccountId(66L);
        record.setAccountType(1);
        stubChargedConfig();
        when(evidenceSubmitApi.queryChainTxHash(EvidenceBizType.GOODS_AUDIT, "CKC-20261006-1a2b3c")).thenReturn(Optional.empty());
        when(chainAccountApi.deductFee(eq(66L), eq(1), eq(100L), eq("CKC-20261006-1a2b3c"), anyString())).thenReturn(true);
        when(evidenceSubmitApi.submit(any(), anyString(), anyString(), anyString())).thenReturn("tx-abc");

        evidenceDomain.process(record);

        verify(evidenceSubmitApi).submit(any(), anyString(), anyString(), anyString());
        verify(chainAccountApi, never()).refundFee(anyLong(), anyInt(), anyLong(), anyString(), anyString());
        verify(evidenceRepository).updateResult(eq(100L), eq("preset-hash"), eq("tx-abc"));
    }

    @Test
    @DisplayName("process: 预扣失败(余额不足)记录置终态 FAIL 写失败原因, 不上链不返还")
    void process_deductFails_marksTerminalFail() {
        BlockEvidenceDTO record = waitingRecord();
        record.setContentHash("preset-hash");
        record.setAccountId(66L);
        record.setAccountType(1);
        stubChargedConfig();
        when(evidenceSubmitApi.queryChainTxHash(EvidenceBizType.GOODS_AUDIT, "CKC-20261006-1a2b3c")).thenReturn(Optional.empty());
        when(chainAccountApi.deductFee(eq(66L), eq(1), eq(100L), eq("CKC-20261006-1a2b3c"), anyString())).thenReturn(false);

        evidenceDomain.process(record);

        verify(evidenceRepository).updateRetry(eq(100L), eq(FAIL_REASON_INSUFFICIENT), eq(EvidenceStateEnum.FAIL));
        verify(evidenceSubmitApi, never()).submit(any(), anyString(), anyString(), anyString());
        verify(chainAccountApi, never()).refundFee(anyLong(), anyInt(), anyLong(), anyString(), anyString());
    }

    @Test
    @DisplayName("process: 上链提交失败先返还预扣费用再上抛, 由调用方 markFail 重试")
    void process_submitFails_refundsThenRethrows() {
        BlockEvidenceDTO record = waitingRecord();
        record.setContentHash("preset-hash");
        record.setAccountId(66L);
        record.setAccountType(1);
        stubChargedConfig();
        when(evidenceSubmitApi.queryChainTxHash(EvidenceBizType.GOODS_AUDIT, "CKC-20261006-1a2b3c")).thenReturn(Optional.empty());
        when(chainAccountApi.deductFee(eq(66L), eq(1), eq(100L), eq("CKC-20261006-1a2b3c"), anyString())).thenReturn(true);
        when(evidenceSubmitApi.submit(any(), anyString(), anyString(), anyString()))
                .thenThrow(new IllegalStateException("chain down"));

        assertThrows(IllegalStateException.class, () -> evidenceDomain.process(record));

        verify(chainAccountApi).refundFee(eq(66L), eq(1), eq(100L), eq("CKC-20261006-1a2b3c"), anyString());
        verify(evidenceRepository, never()).updateResult(anyLong(), anyString(), anyString());
    }

    @Test
    @DisplayName("process: 其它实例已加锁, 跳过处理返回 false 不碰链")
    void process_lockHeldElsewhere_skips() throws InterruptedException {
        when(redissonClient.getLock(anyString())).thenReturn(rLock);
        when(rLock.tryLock(eq(0L), eq(60L), any(TimeUnit.class))).thenReturn(false);

        boolean processed = evidenceDomain.process(waitingRecord());

        assertFalse(processed);
        verify(evidenceSubmitApi, never()).queryChainTxHash(any(), anyString());
        verify(rLock, never()).unlock();
    }

    @Test
    @DisplayName("process: 处理完释放分布式锁")
    void process_releasesLock() {
        BlockEvidenceDTO record = waitingRecord();
        record.setContentHash("preset-hash");
        stubFreeConfig();
        when(evidenceSubmitApi.queryChainTxHash(EvidenceBizType.GOODS_AUDIT, "CKC-20261006-1a2b3c")).thenReturn(Optional.empty());
        when(evidenceSubmitApi.submit(any(), anyString(), anyString(), anyString())).thenReturn("tx-abc");

        assertTrue(evidenceDomain.process(record));

        verify(rLock).unlock();
    }

    @Test
    @DisplayName("process: 事务提交内按 bizType 反查事件路由 handler 调 onSuccess(业务冗余)")
    void process_commit_routesHandlerOnSuccess() {
        BlockEvidenceDTO record = waitingRecord();
        record.setContentHash("preset-hash");
        stubFreeConfig();
        when(evidenceSubmitApi.queryChainTxHash(EvidenceBizType.GOODS_AUDIT, "CKC-20261006-1a2b3c")).thenReturn(Optional.empty());
        when(evidenceSubmitApi.submit(any(), anyString(), anyString(), anyString())).thenReturn("tx-abc");
        when(evidenceNodeDispatcher.route("goods:spu:audit:pass")).thenReturn(Optional.of(evidenceNodeHandler));

        evidenceDomain.process(record);

        verify(evidenceNodeHandler).onSuccess(record);
    }

    @Test
    @DisplayName("process: 分发 onSuccess 前回填内存 record (chainTxHash/contentHash/SUCCESS), handler 可读链上结果")
    void process_backfillsRecordBeforeDispatch() {
        BlockEvidenceDTO record = waitingRecord();
        record.setContentHash("preset-hash");
        stubFreeConfig();
        when(evidenceSubmitApi.queryChainTxHash(EvidenceBizType.GOODS_AUDIT, "CKC-20261006-1a2b3c")).thenReturn(Optional.empty());
        when(evidenceSubmitApi.submit(any(), anyString(), anyString(), anyString())).thenReturn("tx-abc");
        when(evidenceNodeDispatcher.route("goods:spu:audit:pass")).thenReturn(Optional.of(evidenceNodeHandler));
        record.setChainTxHash(null);
        record.setEvidenceState(EvidenceStateEnum.WAIT);

        evidenceDomain.process(record);

        assertEquals("tx-abc", record.getChainTxHash());
        assertEquals("preset-hash", record.getContentHash());
        assertEquals(EvidenceStateEnum.SUCCESS, record.getEvidenceState());
    }

    @Test
    @DisplayName("process: 无 handler(已下线节点) 告警但提交不回滚, 防记录卡死")
    void process_noHandler_stillCommits() {
        BlockEvidenceDTO record = waitingRecord();
        record.setContentHash("preset-hash");
        stubFreeConfig();
        when(evidenceSubmitApi.queryChainTxHash(EvidenceBizType.GOODS_AUDIT, "CKC-20261006-1a2b3c")).thenReturn(Optional.empty());
        when(evidenceSubmitApi.submit(any(), anyString(), anyString(), anyString())).thenReturn("tx-abc");
        when(evidenceNodeDispatcher.route("goods:spu:audit:pass")).thenReturn(Optional.empty());

        evidenceDomain.process(record);

        verify(evidenceRepository).updateResult(eq(100L), eq("preset-hash"), eq("tx-abc"));
        verify(evidenceNodeHandler, never()).onSuccess(any());
    }

    @Test
    @DisplayName("markFail: 未达重试上限回 WAIT 等下轮")
    void markFail_belowThreshold_staysWaiting() {
        evidenceDomain.markFail(100L, "boom");

        verify(evidenceRepository).updateRetry(eq(100L), eq("boom"), eq(EvidenceStateEnum.WAIT));
    }

    @Test
    @DisplayName("markFail: 达到重试上限置 FAIL 终态")
    void markFail_reachesThreshold_marksFail() {
        BlockEvidenceDTO record = waitingRecord();
        record.setRetryCount(4);
        when(evidenceRepository.findById(100L)).thenReturn(record);

        evidenceDomain.markFail(100L, "boom");

        verify(evidenceRepository).updateRetry(eq(100L), eq("boom"), eq(EvidenceStateEnum.FAIL));
    }

    @Test
    @DisplayName("pageByQuery: 透传仓储分页查询")
    void pageByQuery_delegates() {
        EvidenceQuery query = new EvidenceQuery();

        evidenceDomain.pageByQuery(query);

        verify(evidenceRepository).pageByQuery(query);
    }
}
