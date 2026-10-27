package com.newzkl.platform.plugin.blockchain.domain.impl;

import com.newzkl.platform.plugin.blockchain.domain.adapt.repository.EvidenceRepository;
import com.newzkl.platform.plugin.blockchain.domain.adapt.api.ChainAccountApi;
import com.newzkl.platform.plugin.blockchain.domain.adapt.api.EvidenceSubmitApi;
import com.newzkl.platform.plugin.blockchain.domain.adapt.api.BlockchainConfigApi;
import com.newzkl.platform.plugin.blockchain.domain.adapt.handler.EvidenceNodeHandler;
import com.newzkl.platform.plugin.blockchain.facade.model.BlockchainConfigVO;
import com.newzkl.platform.plugin.blockchain.model.dto.BlockEvidenceDTO;
import com.newzkl.platform.plugin.blockchain.model.dto.EvidenceVerifyDTO;
import com.newzkl.platform.plugin.blockchain.model.enums.EvidenceBizType;
import com.newzkl.platform.base.common.core.model.enums.EvidenceStateEnum;
import com.newzkl.platform.base.common.core.model.exception.PlatformException;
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

import java.util.List;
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
 * 扣费段用例覆盖 收费推进 / 余额不足终态失败 / 免费零动账 / CAS 重入跳过;
 * 上链段零动账, 退款仅发生在 markFail 终态</p>
 *
 * @author noah
 */
@ExtendWith(MockitoExtension.class)
@DisplayName("存证领域: 幂等落库 + 扣费段 + 预查上链 + 事务提交 + 失败重试终态退款")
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
     * 构造一条上链失败记录 (手动重试入参)
     */
    private BlockEvidenceDTO failRecord() {
        BlockEvidenceDTO record = waitingRecord();
        record.setEvidenceState(EvidenceStateEnum.FAIL);
        record.setRetryCount(3);
        record.setAccountId(66L);
        record.setAccountType(1);
        record.setFeeCent(100L);
        return record;
    }

    /**
     * 构造一条已上链记录 (链上核验入参)
     */
    private BlockEvidenceDTO successRecord() {
        BlockEvidenceDTO record = waitingRecord();
        record.setEvidenceState(EvidenceStateEnum.SUCCESS);
        record.setChainTxHash("tx-abc");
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
     * 桩平台配置为收费上链 (受控场景 + 单价 100 分)
     */
    private void stubChargedConfig() {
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
        stubLockAcquired();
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
        stubLockAcquired();
        when(evidenceSubmitApi.queryChainTxHash(EvidenceBizType.GOODS_AUDIT, "CKC-20261006-1a2b3c"))
                .thenReturn(Optional.of("tx-abc"));

        evidenceDomain.process(record);

        verify(evidenceSubmitApi, never()).submit(any(), anyString(), anyString(), anyString());
        verify(evidenceRepository).updateResult(eq(100L), eq("preset-hash"), eq("tx-abc"));
    }

    @Test
    @DisplayName("process: 上链段零动账 (费用已在扣费段扣过, 不扣不退)")
    void process_charged_noLedgerOps() {
        BlockEvidenceDTO record = waitingRecord();
        record.setContentHash("preset-hash");
        record.setAccountId(66L);
        record.setAccountType(1);
        record.setFeeCent(100L);
        stubLockAcquired();
        when(evidenceSubmitApi.queryChainTxHash(EvidenceBizType.GOODS_AUDIT, "CKC-20261006-1a2b3c")).thenReturn(Optional.empty());
        when(evidenceSubmitApi.submit(any(), anyString(), anyString(), anyString())).thenReturn("tx-abc");

        evidenceDomain.process(record);

        verify(evidenceSubmitApi).submit(any(), anyString(), anyString(), anyString());
        verify(chainAccountApi, never()).deductFee(anyLong(), anyInt(), anyLong(), anyString(), anyString());
        verify(chainAccountApi, never()).refundFee(anyLong(), anyInt(), anyLong(), anyString(), anyString());
        verify(evidenceRepository).updateResult(eq(100L), eq("preset-hash"), eq("tx-abc"));
    }

    @Test
    @DisplayName("chargeWaiting: 收费记录 CAS 推进上链中并扣费, 不置失败")
    void chargeWaiting_charged_advancesAndDeducts() {
        BlockEvidenceDTO record = waitingRecord();
        record.setAccountId(66L);
        record.setAccountType(1);
        stubChargedConfig();
        when(evidenceRepository.listByState(EvidenceStateEnum.WAIT, 100)).thenReturn(List.of(record));
        when(evidenceRepository.markChaining(100L, 100L)).thenReturn(true);
        when(chainAccountApi.deductFee(eq(66L), eq(1), eq(100L), eq("CKC-20261006-1a2b3c"), anyString())).thenReturn(true);

        int charged = evidenceDomain.chargeWaiting(100);

        assertEquals(1, charged);
        verify(evidenceRepository, never()).updateRetry(anyLong(), anyString(), any());
    }

    @Test
    @DisplayName("chargeWaiting: 扣费失败(余额不足)置终态 FAIL 写失败原因, 不上链")
    void chargeWaiting_deductFails_marksTerminalFail() {
        BlockEvidenceDTO record = waitingRecord();
        record.setAccountId(66L);
        record.setAccountType(1);
        stubChargedConfig();
        when(evidenceRepository.listByState(EvidenceStateEnum.WAIT, 100)).thenReturn(List.of(record));
        when(evidenceRepository.markChaining(100L, 100L)).thenReturn(true);
        when(chainAccountApi.deductFee(eq(66L), eq(1), eq(100L), eq("CKC-20261006-1a2b3c"), anyString())).thenReturn(false);

        int charged = evidenceDomain.chargeWaiting(100);

        assertEquals(0, charged);
        verify(evidenceRepository).updateRetry(eq(100L), eq(FAIL_REASON_INSUFFICIENT), eq(EvidenceStateEnum.FAIL));
    }

    @Test
    @DisplayName("chargeWaiting: 免费(未配价/缺账户)直接推进零动账")
    void chargeWaiting_free_advancesWithoutLedger() {
        BlockEvidenceDTO record = waitingRecord();
        when(blockchainConfigApi.queryConfig()).thenReturn(new BlockchainConfigVO());
        when(evidenceRepository.listByState(EvidenceStateEnum.WAIT, 100)).thenReturn(List.of(record));
        when(evidenceRepository.markChaining(100L, null)).thenReturn(true);

        int charged = evidenceDomain.chargeWaiting(100);

        assertEquals(1, charged);
        verify(chainAccountApi, never()).deductFee(anyLong(), anyInt(), anyLong(), anyString(), anyString());
        verify(evidenceRepository, never()).updateRetry(anyLong(), anyString(), any());
    }

    @Test
    @DisplayName("chargeWaiting: CAS 未命中(已推进/并发重入)跳过, 不重复扣费")
    void chargeWaiting_casMiss_skipsDeduct() {
        BlockEvidenceDTO record = waitingRecord();
        record.setAccountId(66L);
        record.setAccountType(1);
        stubChargedConfig();
        when(evidenceRepository.listByState(EvidenceStateEnum.WAIT, 100)).thenReturn(List.of(record));
        when(evidenceRepository.markChaining(100L, 100L)).thenReturn(false);

        int charged = evidenceDomain.chargeWaiting(100);

        assertEquals(0, charged);
        verify(chainAccountApi, never()).deductFee(anyLong(), anyInt(), anyLong(), anyString(), anyString());
    }

    @Test
    @DisplayName("process: 上链提交失败内聚处理 —— markFail 计数留 CHAINING, 返回 false 不抛(重试零动账, 退款只在终态)")
    void process_submitFails_marksFailAndReturnsFalse() {
        BlockEvidenceDTO record = waitingRecord();
        record.setContentHash("preset-hash");
        record.setAccountId(66L);
        record.setAccountType(1);
        record.setFeeCent(100L);
        stubLockAcquired();
        when(evidenceSubmitApi.queryChainTxHash(EvidenceBizType.GOODS_AUDIT, "CKC-20261006-1a2b3c")).thenReturn(Optional.empty());
        when(evidenceSubmitApi.submit(any(), anyString(), anyString(), anyString()))
                .thenThrow(new IllegalStateException("chain down"));

        boolean processed = evidenceDomain.process(record);

        assertFalse(processed);
        verify(evidenceRepository).updateRetry(eq(100L), eq("chain down"), eq(EvidenceStateEnum.CHAINING));
        verify(chainAccountApi, never()).refundFee(anyLong(), anyInt(), anyLong(), anyString(), anyString());
        verify(evidenceRepository, never()).updateResult(anyLong(), anyString(), anyString());
        verify(rLock).unlock();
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
        stubLockAcquired();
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
        stubLockAcquired();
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
        stubLockAcquired();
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
        stubLockAcquired();
        when(evidenceSubmitApi.queryChainTxHash(EvidenceBizType.GOODS_AUDIT, "CKC-20261006-1a2b3c")).thenReturn(Optional.empty());
        when(evidenceSubmitApi.submit(any(), anyString(), anyString(), anyString())).thenReturn("tx-abc");
        when(evidenceNodeDispatcher.route("goods:spu:audit:pass")).thenReturn(Optional.empty());

        evidenceDomain.process(record);

        verify(evidenceRepository).updateResult(eq(100L), eq("preset-hash"), eq("tx-abc"));
        verify(evidenceNodeHandler, never()).onSuccess(any());
    }

    @Test
    @DisplayName("markFail: 未达重试上限留 CHAINING 等下轮 (重试零动账)")
    void markFail_belowThreshold_staysChaining() {
        evidenceDomain.markFail(100L, "boom");

        verify(evidenceRepository).updateRetry(eq(100L), eq("boom"), eq(EvidenceStateEnum.CHAINING));
        verify(chainAccountApi, never()).refundFee(anyLong(), anyInt(), anyLong(), anyString(), anyString());
    }

    @Test
    @DisplayName("markFail: 达到重试上限置 FAIL 终态, 收费记录按 fee_cent 退款一次")
    void markFail_reachesThreshold_marksFailAndRefunds() {
        BlockEvidenceDTO record = waitingRecord();
        record.setRetryCount(2);
        record.setAccountId(66L);
        record.setAccountType(1);
        record.setFeeCent(100L);
        when(evidenceRepository.findById(100L)).thenReturn(record);
        when(evidenceRepository.updateRetry(eq(100L), eq("boom"), eq(EvidenceStateEnum.FAIL))).thenReturn(true);

        evidenceDomain.markFail(100L, "boom");

        verify(chainAccountApi).refundFee(eq(66L), eq(1), eq(100L), eq("CKC-20261006-1a2b3c"), anyString());
    }

    @Test
    @DisplayName("markFail: 终态免费记录不退款")
    void markFail_reachesThreshold_free_noRefund() {
        BlockEvidenceDTO record = waitingRecord();
        record.setRetryCount(2);
        when(evidenceRepository.findById(100L)).thenReturn(record);
        when(evidenceRepository.updateRetry(eq(100L), eq("boom"), eq(EvidenceStateEnum.FAIL))).thenReturn(true);

        evidenceDomain.markFail(100L, "boom");

        verify(chainAccountApi, never()).refundFee(anyLong(), anyInt(), anyLong(), anyString(), anyString());
    }

    @Test
    @DisplayName("markFail: 终态迁移未命中(并发重入)不退款, 守卫重复退款")
    void markFail_terminalUpdateMissed_noRefund() {
        BlockEvidenceDTO record = waitingRecord();
        record.setRetryCount(2);
        record.setAccountId(66L);
        record.setAccountType(1);
        record.setFeeCent(100L);
        when(evidenceRepository.findById(100L)).thenReturn(record);
        when(evidenceRepository.updateRetry(eq(100L), eq("boom"), eq(EvidenceStateEnum.FAIL))).thenReturn(false);

        evidenceDomain.markFail(100L, "boom");

        verify(chainAccountApi, never()).refundFee(anyLong(), anyInt(), anyLong(), anyString(), anyString());
    }

    @Test
    @DisplayName("pageByQuery: 透传仓储分页查询")
    void pageByQuery_delegates() {
        EvidenceQuery query = new EvidenceQuery();

        evidenceDomain.pageByQuery(query);

        verify(evidenceRepository).pageByQuery(query);
    }

    @Test
    @DisplayName("manualRetry: 收费记录扣费后同步上链回填 SUCCESS, 不返还")
    void manualRetry_charged_deductsThenChains() {
        BlockEvidenceDTO record = failRecord();
        record.setContentHash("preset-hash");
        stubLockAcquired();
        when(evidenceRepository.findById(100L)).thenReturn(record);
        when(chainAccountApi.deductFee(eq(66L), eq(1), eq(100L), eq("CKC-20261006-1a2b3c-MR"), anyString())).thenReturn(true);
        when(evidenceSubmitApi.queryChainTxHash(EvidenceBizType.GOODS_AUDIT, "CKC-20261006-1a2b3c")).thenReturn(Optional.empty());
        when(evidenceSubmitApi.submit(any(), anyString(), anyString(), anyString())).thenReturn("tx-abc");

        evidenceDomain.manualRetry(100L);

        verify(evidenceRepository).updateResult(eq(100L), eq("preset-hash"), eq("tx-abc"));
        verify(chainAccountApi, never()).refundFee(anyLong(), anyInt(), anyLong(), anyString(), anyString());
        verify(rLock).unlock();
    }

    @Test
    @DisplayName("manualRetry: 免费(fee_cent null)零动账直接上链")
    void manualRetry_free_noDeduct() {
        BlockEvidenceDTO record = failRecord();
        record.setFeeCent(null);
        record.setContentHash("preset-hash");
        stubLockAcquired();
        when(evidenceRepository.findById(100L)).thenReturn(record);
        when(evidenceSubmitApi.queryChainTxHash(EvidenceBizType.GOODS_AUDIT, "CKC-20261006-1a2b3c")).thenReturn(Optional.empty());
        when(evidenceSubmitApi.submit(any(), anyString(), anyString(), anyString())).thenReturn("tx-abc");

        evidenceDomain.manualRetry(100L);

        verify(chainAccountApi, never()).deductFee(anyLong(), anyInt(), anyLong(), anyString(), anyString());
        verify(evidenceRepository).updateResult(eq(100L), eq("preset-hash"), eq("tx-abc"));
    }

    @Test
    @DisplayName("manualRetry: 扣费失败(余额不足)抛费用不足, 钱未动留 FAIL 可充值后再点")
    void manualRetry_deductFails_throwsInsufficient() {
        BlockEvidenceDTO record = failRecord();
        stubLockAcquired();
        when(evidenceRepository.findById(100L)).thenReturn(record);
        when(chainAccountApi.deductFee(eq(66L), eq(1), eq(100L), eq("CKC-20261006-1a2b3c-MR"), anyString())).thenReturn(false);

        PlatformException ex = assertThrows(PlatformException.class, () -> evidenceDomain.manualRetry(100L));

        assertTrue(ex.getMessage().contains("费用不足"));
        verify(evidenceSubmitApi, never()).submit(any(), anyString(), anyString(), anyString());
        verify(evidenceRepository, never()).updateRetry(anyLong(), anyString(), any());
        verify(chainAccountApi, never()).refundFee(anyLong(), anyInt(), anyLong(), anyString(), anyString());
    }

    @Test
    @DisplayName("manualRetry: 上链提交失败不返还不落失败原因(扣款靠事务回滚冲销) + 抛带原因业务异常")
    void manualRetry_submitFails_noRefundRollbackCoversDeduct() {
        BlockEvidenceDTO record = failRecord();
        record.setContentHash("preset-hash");
        stubLockAcquired();
        when(evidenceRepository.findById(100L)).thenReturn(record);
        when(chainAccountApi.deductFee(eq(66L), eq(1), eq(100L), eq("CKC-20261006-1a2b3c-MR"), anyString())).thenReturn(true);
        when(evidenceSubmitApi.queryChainTxHash(EvidenceBizType.GOODS_AUDIT, "CKC-20261006-1a2b3c")).thenReturn(Optional.empty());
        when(evidenceSubmitApi.submit(any(), anyString(), anyString(), anyString()))
                .thenThrow(new IllegalStateException("chain down"));

        PlatformException ex = assertThrows(PlatformException.class, () -> evidenceDomain.manualRetry(100L));

        assertTrue(ex.getMessage().contains("重新上链失败"));
        verify(chainAccountApi, never()).refundFee(anyLong(), anyInt(), anyLong(), anyString(), anyString());
        verify(evidenceRepository, never()).updateRetry(anyLong(), anyString(), any());
        verify(evidenceRepository, never()).updateResult(anyLong(), anyString(), anyString());
    }

    @Test
    @DisplayName("manualRetry: 状态非 FAIL(上链中/已上链)拒绝, 不动账")
    void manualRetry_stateNotFail_rejected() {
        BlockEvidenceDTO record = failRecord();
        record.setEvidenceState(EvidenceStateEnum.CHAINING);
        stubLockAcquired();
        when(evidenceRepository.findById(100L)).thenReturn(record);

        assertThrows(PlatformException.class, () -> evidenceDomain.manualRetry(100L));

        verify(chainAccountApi, never()).deductFee(anyLong(), anyInt(), anyLong(), anyString(), anyString());
        verify(evidenceSubmitApi, never()).submit(any(), anyString(), anyString(), anyString());
    }

    @Test
    @DisplayName("manualRetry: 锁被占(双击/任务侧并发)拒绝, 提示勿重复提交")
    void manualRetry_lockHeld_throwsBusy() throws InterruptedException {
        BlockEvidenceDTO record = failRecord();
        when(evidenceRepository.findById(100L)).thenReturn(record);
        when(redissonClient.getLock(anyString())).thenReturn(rLock);
        when(rLock.tryLock(eq(0L), eq(60L), any(TimeUnit.class))).thenReturn(false);

        assertThrows(PlatformException.class, () -> evidenceDomain.manualRetry(100L));

        verify(chainAccountApi, never()).deductFee(anyLong(), anyInt(), anyLong(), anyString(), anyString());
        verify(rLock, never()).unlock();
    }

    @Test
    @DisplayName("verify: 链上 hash 与本地回执一致, CAS 推进已核验并返回核验结果")
    void verify_hashMatches_marksVerified() {
        BlockEvidenceDTO record = successRecord();
        when(evidenceRepository.findByEvidenceNo("CKC-20261006-1a2b3c")).thenReturn(record);
        when(evidenceSubmitApi.queryChainTxHash(EvidenceBizType.GOODS_AUDIT, "CKC-20261006-1a2b3c"))
                .thenReturn(Optional.of("tx-abc"));

        EvidenceVerifyDTO result = evidenceDomain.verify("CKC-20261006-1a2b3c");

        verify(evidenceRepository).markVerified(100L);
        verify(evidenceRepository).saveVerifyLog(record);
        assertEquals("CKC-20261006-1a2b3c", result.getEvidenceNo());
        assertEquals("商品审核通过", result.getBizTypeDesc());
        assertEquals("tx-abc", result.getChainTxHash());
    }

    @Test
    @DisplayName("verify: 已核验记录重复核验为查询语义, 直接回显不回查链")
    void verify_alreadyVerified_querySemantics() {
        BlockEvidenceDTO record = successRecord();
        record.setEvidenceState(EvidenceStateEnum.VERIFIED);
        when(evidenceRepository.findByEvidenceNo("CKC-20261006-1a2b3c")).thenReturn(record);

        EvidenceVerifyDTO result = evidenceDomain.verify("CKC-20261006-1a2b3c");

        assertEquals("CKC-20261006-1a2b3c", result.getEvidenceNo());
        assertEquals("tx-abc", result.getChainTxHash());
        verify(evidenceRepository).saveVerifyLog(record);
        verify(evidenceSubmitApi, never()).queryChainTxHash(any(), anyString());
        verify(evidenceRepository, never()).markVerified(anyLong());
    }

    @Test
    @DisplayName("listRecentChained: 无登录态时按限量委托仓储 (圈定参数为 null 不拼)")
    void listRecentChained_delegates() {
        evidenceDomain.listRecentChained();

        verify(evidenceRepository).listRecentChained(10, null, null);
    }

    @Test
    @DisplayName("listRecentVerifyLogs: 无登录态时按限量委托仓储 (圈定参数为 null 不拼)")
    void listRecentVerifyLogs_delegates() {
        evidenceDomain.listRecentVerifyLogs();

        verify(evidenceRepository).listRecentVerifyLogs(10, null, null);
    }

    @Test
    @DisplayName("verify: 存证编号不存在, 抛业务异常")
    void verify_recordMissing_throws() {
        when(evidenceRepository.findByEvidenceNo("CKC-20261006-none")).thenReturn(null);

        assertThrows(PlatformException.class, () -> evidenceDomain.verify("CKC-20261006-none"));

        verify(evidenceSubmitApi, never()).queryChainTxHash(any(), anyString());
        verify(evidenceRepository, never()).markVerified(anyLong());
    }

    @Test
    @DisplayName("verify: 非已上链状态拒绝, 不回查链")
    void verify_stateNotSuccess_rejected() {
        BlockEvidenceDTO record = failRecord();
        when(evidenceRepository.findByEvidenceNo("CKC-20261006-1a2b3c")).thenReturn(record);

        assertThrows(PlatformException.class, () -> evidenceDomain.verify("CKC-20261006-1a2b3c"));

        verify(evidenceSubmitApi, never()).queryChainTxHash(any(), anyString());
        verify(evidenceRepository, never()).markVerified(anyLong());
    }

    @Test
    @DisplayName("verify: 链上未查到该存证, 核验失败保持已上链")
    void verify_chainMissing_throws() {
        BlockEvidenceDTO record = successRecord();
        when(evidenceRepository.findByEvidenceNo("CKC-20261006-1a2b3c")).thenReturn(record);
        when(evidenceSubmitApi.queryChainTxHash(EvidenceBizType.GOODS_AUDIT, "CKC-20261006-1a2b3c"))
                .thenReturn(Optional.empty());

        PlatformException ex = assertThrows(PlatformException.class, () -> evidenceDomain.verify("CKC-20261006-1a2b3c"));

        assertTrue(ex.getMessage().contains("链上未查到"));
        verify(evidenceRepository, never()).markVerified(anyLong());
        verify(evidenceRepository, never()).saveVerifyLog(any());
    }

    @Test
    @DisplayName("verify: 链上 hash 与本地回执不一致, 核验失败保持已上链")
    void verify_hashMismatch_throws() {
        BlockEvidenceDTO record = successRecord();
        when(evidenceRepository.findByEvidenceNo("CKC-20261006-1a2b3c")).thenReturn(record);
        when(evidenceSubmitApi.queryChainTxHash(EvidenceBizType.GOODS_AUDIT, "CKC-20261006-1a2b3c"))
                .thenReturn(Optional.of("tx-other"));

        PlatformException ex = assertThrows(PlatformException.class, () -> evidenceDomain.verify("CKC-20261006-1a2b3c"));

        assertTrue(ex.getMessage().contains("不一致"));
        verify(evidenceRepository, never()).markVerified(anyLong());
        verify(evidenceRepository, never()).saveVerifyLog(any());
    }

    @Test
    @DisplayName("verify: 记录缺链上交易 hash, 拒绝核验")
    void verify_noLocalHash_rejected() {
        BlockEvidenceDTO record = successRecord();
        record.setChainTxHash(null);
        when(evidenceRepository.findByEvidenceNo("CKC-20261006-1a2b3c")).thenReturn(record);

        assertThrows(PlatformException.class, () -> evidenceDomain.verify("CKC-20261006-1a2b3c"));

        verify(evidenceSubmitApi, never()).queryChainTxHash(any(), anyString());
        verify(evidenceRepository, never()).markVerified(anyLong());
    }
}
