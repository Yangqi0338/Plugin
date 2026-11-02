package com.newzkl.platform.plugin.blockchain.domain.impl;

import com.baomidou.mybatisplus.core.metadata.IPage;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.newzkl.platform.base.common.core.model.constants.TokenConstants;
import com.newzkl.platform.base.common.core.utils.spring.SecurityContextHolder;
import com.newzkl.platform.base.common.ddd.model.enums.account.AccountEnum;
import com.newzkl.platform.plugin.blockchain.domain.adapt.repository.EvidenceRepository;
import com.newzkl.platform.plugin.blockchain.domain.adapt.api.ChainAccountApi;
import com.newzkl.platform.plugin.blockchain.domain.adapt.api.EvidenceSubmitApi;
import com.newzkl.platform.plugin.blockchain.domain.adapt.api.BlockchainConfigApi;
import com.newzkl.platform.plugin.blockchain.domain.adapt.handler.EvidenceNodeHandler;
import com.newzkl.platform.plugin.blockchain.facade.model.BlockchainConfigVO;
import com.newzkl.platform.plugin.blockchain.model.dto.BlockEvidenceDTO;
import com.newzkl.platform.plugin.blockchain.model.dto.EvidenceVerifyDTO;
import com.newzkl.platform.plugin.blockchain.model.dto.EvidenceVerifyLogDTO;
import com.newzkl.platform.base.common.ddd.model.enums.blockchain.BlockchainEnum.BizType;
import com.newzkl.platform.base.common.ddd.model.enums.blockchain.BlockchainEnum.State;
import com.newzkl.platform.base.common.core.model.exception.BusinessException;
import com.newzkl.platform.plugin.blockchain.model.query.EvidenceQuery;
import com.newzkl.platform.plugin.blockchain.model.update.EvidenceUpdate;
import org.junit.jupiter.api.AfterEach;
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
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.argThat;
import static org.mockito.ArgumentMatchers.anyInt;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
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
        // 存量业务用例默认平台态 (数据权限放行, 不设 accountId); 数据权限/无登录态用例自行改设
        SecurityContextHolder.set(TokenConstants.DETAILS_IDENTITY, String.valueOf(AccountEnum.Identity.PLATFORM.getCode()));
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

    @AfterEach
    void tearDown() {
        // 清登录态, 防线程变量跨用例残留
        SecurityContextHolder.remove();
    }

    /**
     * 设置登录态 (TTL 线程变量): 数据权限用例自设身份覆盖 setUp 的默认平台态
     */
    private void loginAs(Long accountId, AccountEnum.Identity identity) {
        SecurityContextHolder.set(TokenConstants.DETAILS_IDENTITY, String.valueOf(identity.getCode()));
        if (accountId != null) {
            // 令牌拦截器存的是字符串, getAccountId 按 String 取, 存 Long 会 CCE
            SecurityContextHolder.set(TokenConstants.DETAILS_ACCOUNT_ID, String.valueOf(accountId));
        }
    }

    /**
     * 构造一条待上链记录
     */
    private BlockEvidenceDTO waitingRecord() {
        BlockEvidenceDTO record = new BlockEvidenceDTO();
        record.setId(100L);
        record.setBizType(BizType.GOODS_AUDIT);
        record.setBizNo("9527");
        record.setEvidenceNo("CKC-20261006-1a2b3c");
        record.setEvidenceState(State.WAIT);
        record.setRetryCount(0);
        return record;
    }

    /**
     * 构造一条上链失败记录 (手动重试入参)
     */
    private BlockEvidenceDTO failRecord() {
        BlockEvidenceDTO record = waitingRecord();
        record.setEvidenceState(State.FAIL);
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
        record.setEvidenceState(State.SUCCESS);
        record.setChainTxHash("tx-abc");
        return record;
    }

    /**
     * 桩抢锁成功 (上链段/重试链路按 业务类型:业务编号 加分布式锁, finally 持锁校验通过释放)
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

    /**
     * 构造扣费段 CAS 推进的期望更新参数
     */
    private EvidenceUpdate chargeAdvance(Long feeCent) {
        return new EvidenceUpdate().setId(100L).setExpect(State.WAIT).setTarget(State.CHAINING).setFeeCent(feeCent);
    }

    /**
     * 构造失败推进 (retry 计数自增) 的期望更新参数
     */
    private EvidenceUpdate failAdvance(State target, String reason) {
        return new EvidenceUpdate().setId(100L).setTarget(target).setFailReason(reason).setCountRetry(true);
    }

    /**
     * 构造按状态拉取的分页结果
     */
    private IPage<BlockEvidenceDTO> statePage(BlockEvidenceDTO record) {
        Page<BlockEvidenceDTO> page = new Page<>(1, 100, 1);
        page.setRecords(List.of(record));
        return page;
    }

    /**
     * 桩上链段扫描 (按 CHAINING 拉取返回单条记录)
     */
    private void stubOnChainScan(BlockEvidenceDTO record) {
        when(evidenceRepository.pageByQuery(argThat(q -> q.getEvidenceState() == State.CHAINING))).thenReturn(statePage(record));
    }

    @Test
    @DisplayName("preEvidence: 首次落库返回 true, 存证编号落库即生成")
    void preEvidence_firstInsert_returnsTrue() {
        BlockEvidenceDTO record = waitingRecord();
        record.setEvidenceNo(null);
        when(evidenceRepository.find(null, BizType.GOODS_AUDIT, "9527", null))
                .thenReturn(null);
        when(evidenceRepository.create(any(BlockEvidenceDTO.class))).thenReturn(1L);
        when(evidenceSubmitApi.clientId()).thenReturn("ckc");

        boolean inserted = evidenceDomain.preEvidence(record);

        assertTrue(inserted);
        assertEquals(State.WAIT, record.getEvidenceState());
        String evidenceNo = record.getEvidenceNo();
        assertNotNull(evidenceNo);
        assertTrue(evidenceNo.matches("CKC-\\d{8}-[0-9a-z]{1,13}"), "编号格式应为 CKC-{yyyyMMdd}-{雪花ID36进制} : " + evidenceNo);
        verify(evidenceRepository).create(record);
    }

    @Test
    @DisplayName("preEvidence: (bizType,bizNo) 已存在返回 false 且不重复插入")
    void preEvidence_alreadyExists_returnsFalseAndSkips() {
        BlockEvidenceDTO record = waitingRecord();
        when(evidenceSubmitApi.clientId()).thenReturn("ckc");
        when(evidenceRepository.find(null, BizType.GOODS_AUDIT, "9527", null))
                .thenReturn(new BlockEvidenceDTO());

        boolean inserted = evidenceDomain.preEvidence(record);

        assertFalse(inserted);
        verify(evidenceRepository, never()).create(any());
    }

    @Test
    @DisplayName("preEvidence: 并发唯一键冲突视为已存在, 返回 false 不阻断")
    void preEvidence_duplicateKey_race_returnsFalse() {
        BlockEvidenceDTO record = waitingRecord();
        when(evidenceSubmitApi.clientId()).thenReturn("ckc");
        when(evidenceRepository.find(null, BizType.GOODS_AUDIT, "9527", null))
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
        when(evidenceSubmitApi.clientId()).thenReturn("ckc");
        when(evidenceRepository.find(null, BizType.GOODS_AUDIT, "9527", null))
                .thenReturn(null);
        when(evidenceRepository.create(any(BlockEvidenceDTO.class)))
                .thenThrow(new IllegalStateException("db down"));

        assertThrows(IllegalStateException.class, () -> evidenceDomain.preEvidence(record));
    }

    @Test
    @DisplayName("processOnChain: 链上预查不存在才提交, 以 evidenceNo 为链侧幂等键")
    void process_notOnChain_submitsThenCommits() {
        BlockEvidenceDTO record = waitingRecord();
        stubOnChainScan(record);
        stubLockAcquired();
        when(evidenceSubmitApi.queryChainTxHash(BizType.GOODS_AUDIT, "CKC-20261006-1a2b3c")).thenReturn(Optional.empty());
        when(evidenceSubmitApi.submit(eq(BizType.GOODS_AUDIT), eq("CKC-20261006-1a2b3c"), eq("preset-hash"), anyString()))
                .thenReturn("tx-abc");
        record.setContentHash("preset-hash");

        evidenceDomain.processOnChain();

        ArgumentCaptor<String> metaCaptor = ArgumentCaptor.forClass(String.class);
        verify(evidenceSubmitApi).submit(eq(BizType.GOODS_AUDIT), eq("CKC-20261006-1a2b3c"), eq("preset-hash"), metaCaptor.capture());
        assertTrue(metaCaptor.getValue().contains("\"bizType\":1"));
        assertTrue(metaCaptor.getValue().contains("\"bizNode\":\"GOODS_AUDIT\""));
        assertTrue(metaCaptor.getValue().contains("\"event\":\"goods:spu:audit:pass\""));

        // 事务提交: 回填 SUCCESS(重试清零) + 节点后置业务冗余
        verify(evidenceRepository).update(EvidenceUpdate.success(100L, "preset-hash", "tx-abc"));
        // 未配置价格 = 免费上链, 不动账
        verify(chainAccountApi, never()).deductFee(anyLong(), anyInt(), anyLong(), anyString(), anyString());
    }

    @Test
    @DisplayName("processOnChain: 链上已存在(中断窗口)直接取回交易 hash, 不重复上链")
    void process_alreadyOnChain_skipsSubmit() {
        BlockEvidenceDTO record = waitingRecord();
        stubOnChainScan(record);
        record.setContentHash("preset-hash");
        stubLockAcquired();
        when(evidenceSubmitApi.queryChainTxHash(BizType.GOODS_AUDIT, "CKC-20261006-1a2b3c"))
                .thenReturn(Optional.of("tx-abc"));

        evidenceDomain.processOnChain();

        verify(evidenceSubmitApi, never()).submit(any(), anyString(), anyString(), anyString());
        verify(evidenceRepository).update(EvidenceUpdate.success(100L, "preset-hash", "tx-abc"));
    }

    @Test
    @DisplayName("processOnChain: 上链段零动账 (费用已在扣费段扣过, 不扣不退)")
    void process_charged_noLedgerOps() {
        BlockEvidenceDTO record = waitingRecord();
        stubOnChainScan(record);
        record.setContentHash("preset-hash");
        record.setAccountId(66L);
        record.setAccountType(1);
        record.setFeeCent(100L);
        stubLockAcquired();
        when(evidenceSubmitApi.queryChainTxHash(BizType.GOODS_AUDIT, "CKC-20261006-1a2b3c")).thenReturn(Optional.empty());
        when(evidenceSubmitApi.submit(any(), anyString(), anyString(), anyString())).thenReturn("tx-abc");

        evidenceDomain.processOnChain();

        verify(evidenceSubmitApi).submit(any(), anyString(), anyString(), anyString());
        verify(chainAccountApi, never()).deductFee(anyLong(), anyInt(), anyLong(), anyString(), anyString());
        verify(chainAccountApi, never()).refundFee(anyLong(), anyInt(), anyLong(), anyString(), anyString());
        verify(evidenceRepository).update(EvidenceUpdate.success(100L, "preset-hash", "tx-abc"));
    }

    @Test
    @DisplayName("processCharge: 收费记录 CAS 推进上链中并扣费, 不置失败")
    void chargeWaiting_charged_advancesAndDeducts() {
        BlockEvidenceDTO record = waitingRecord();
        record.setAccountId(66L);
        record.setAccountType(1);
        stubChargedConfig();
        stubLockAcquired();
        when(evidenceRepository.pageByQuery(argThat(q -> q.getEvidenceState() == State.WAIT))).thenReturn(statePage(record));
        when(evidenceRepository.update(eq(chargeAdvance(100L)))).thenReturn(true);
        when(chainAccountApi.deductFee(eq(66L), eq(1), eq(100L), eq("CKC-20261006-1a2b3c"), anyString())).thenReturn(true);

        evidenceDomain.processCharge();
        verify(evidenceRepository, never()).update(argThat(EvidenceUpdate::isCountRetry));
    }

    @Test
    @DisplayName("processCharge: 扣费失败(余额不足)置终态 FAIL 写失败原因, 不上链")
    void chargeWaiting_deductFails_marksTerminalFail() {
        BlockEvidenceDTO record = waitingRecord();
        record.setAccountId(66L);
        record.setAccountType(1);
        stubChargedConfig();
        stubLockAcquired();
        when(evidenceRepository.pageByQuery(argThat(q -> q.getEvidenceState() == State.WAIT))).thenReturn(statePage(record));
        when(evidenceRepository.update(eq(chargeAdvance(100L)))).thenReturn(true);
        when(chainAccountApi.deductFee(eq(66L), eq(1), eq(100L), eq("CKC-20261006-1a2b3c"), anyString())).thenReturn(false);

        evidenceDomain.processCharge();
        verify(evidenceRepository).update(failAdvance(State.FAIL, FAIL_REASON_INSUFFICIENT));
    }

    @Test
    @DisplayName("processCharge: 免费(未配价/缺账户)直接推进零动账")
    void chargeWaiting_free_advancesWithoutLedger() {
        BlockEvidenceDTO record = waitingRecord();
        when(blockchainConfigApi.queryConfig()).thenReturn(new BlockchainConfigVO());
        stubLockAcquired();
        when(evidenceRepository.pageByQuery(argThat(q -> q.getEvidenceState() == State.WAIT))).thenReturn(statePage(record));
        when(evidenceRepository.update(eq(chargeAdvance(null)))).thenReturn(true);

        evidenceDomain.processCharge();
        verify(chainAccountApi, never()).deductFee(anyLong(), anyInt(), anyLong(), anyString(), anyString());
        verify(evidenceRepository, never()).update(argThat(EvidenceUpdate::isCountRetry));
    }

    @Test
    @DisplayName("processCharge: CAS 未命中(已推进/并发重入)跳过, 不重复扣费")
    void chargeWaiting_casMiss_skipsDeduct() {
        BlockEvidenceDTO record = waitingRecord();
        record.setAccountId(66L);
        record.setAccountType(1);
        stubChargedConfig();
        stubLockAcquired();
        when(evidenceRepository.pageByQuery(argThat(q -> q.getEvidenceState() == State.WAIT))).thenReturn(statePage(record));
        when(evidenceRepository.update(eq(chargeAdvance(100L)))).thenReturn(false);

        evidenceDomain.processCharge();
        verify(chainAccountApi, never()).deductFee(anyLong(), anyInt(), anyLong(), anyString(), anyString());
    }

    @Test
    @DisplayName("processCharge: 锁被其它实例占用跳过该条不扣费, 不中断本轮")
    void chargeWaiting_lockHeldElsewhere_skipsRecord() throws InterruptedException {
        BlockEvidenceDTO record = waitingRecord();
        record.setAccountId(66L);
        record.setAccountType(1);
        when(redissonClient.getLock(anyString())).thenReturn(rLock);
        when(rLock.tryLock(eq(0L), eq(60L), any(TimeUnit.class))).thenReturn(false);
        when(evidenceRepository.pageByQuery(argThat(q -> q.getEvidenceState() == State.WAIT))).thenReturn(statePage(record));

        evidenceDomain.processCharge();
        verify(evidenceRepository, never()).update(any(EvidenceUpdate.class));
        verify(chainAccountApi, never()).deductFee(anyLong(), anyInt(), anyLong(), anyString(), anyString());
        verify(rLock, never()).unlock();
    }

    @Test
    @DisplayName("processOnChain: 上链提交失败内聚处理 —— markFail 计数留 CHAINING, 返回 false 不抛(重试零动账, 退款只在终态)")
    void process_submitFails_marksFailAndReturnsFalse() {
        BlockEvidenceDTO record = waitingRecord();
        stubOnChainScan(record);
        record.setContentHash("preset-hash");
        record.setAccountId(66L);
        record.setAccountType(1);
        record.setFeeCent(100L);
        stubLockAcquired();
        when(evidenceSubmitApi.queryChainTxHash(BizType.GOODS_AUDIT, "CKC-20261006-1a2b3c")).thenReturn(Optional.empty());
        when(evidenceSubmitApi.submit(any(), anyString(), anyString(), anyString()))
                .thenThrow(new IllegalStateException("chain down"));

        evidenceDomain.processOnChain();

        verify(evidenceRepository).update(failAdvance(State.CHAINING, "chain down"));
        verify(chainAccountApi, never()).refundFee(anyLong(), anyInt(), anyLong(), anyString(), anyString());
        verify(evidenceRepository, never()).update(argThat(u -> u.getTarget() == State.SUCCESS));
        verify(rLock).unlock();
    }

    @Test
    @DisplayName("processOnChain: 其它实例已加锁, 跳过处理返回 false 不碰链")
    void process_lockHeldElsewhere_skips() throws InterruptedException {
        stubOnChainScan(waitingRecord());
        when(redissonClient.getLock(anyString())).thenReturn(rLock);
        when(rLock.tryLock(eq(0L), eq(60L), any(TimeUnit.class))).thenReturn(false);

        evidenceDomain.processOnChain();

        verify(evidenceSubmitApi, never()).queryChainTxHash(any(), anyString());
        verify(rLock, never()).unlock();
    }

    @Test
    @DisplayName("processOnChain: 处理完释放分布式锁")
    void process_releasesLock() {
        BlockEvidenceDTO record = waitingRecord();
        stubOnChainScan(record);
        record.setContentHash("preset-hash");
        stubLockAcquired();
        when(evidenceSubmitApi.queryChainTxHash(BizType.GOODS_AUDIT, "CKC-20261006-1a2b3c")).thenReturn(Optional.empty());
        when(evidenceSubmitApi.submit(any(), anyString(), anyString(), anyString())).thenReturn("tx-abc");

        evidenceDomain.processOnChain();

        verify(rLock).unlock();
    }

    @Test
    @DisplayName("processOnChain: 事务提交内按 bizType 反查事件路由 handler 调 onChainSuccess(业务冗余)")
    void process_commit_routesHandlerOnSuccess() {
        BlockEvidenceDTO record = waitingRecord();
        stubOnChainScan(record);
        record.setContentHash("preset-hash");
        stubLockAcquired();
        when(evidenceSubmitApi.queryChainTxHash(BizType.GOODS_AUDIT, "CKC-20261006-1a2b3c")).thenReturn(Optional.empty());
        when(evidenceSubmitApi.submit(any(), anyString(), anyString(), anyString())).thenReturn("tx-abc");
        when(evidenceNodeDispatcher.route("goods:spu:audit:pass")).thenReturn(Optional.of(evidenceNodeHandler));

        evidenceDomain.processOnChain();

        verify(evidenceNodeHandler).onChainSuccess(record);
    }

    @Test
    @DisplayName("processOnChain: 分发 onChainSuccess 前回填内存 record (chainTxHash/contentHash/SUCCESS), handler 可读链上结果")
    void process_backfillsRecordBeforeDispatch() {
        BlockEvidenceDTO record = waitingRecord();
        stubOnChainScan(record);
        record.setContentHash("preset-hash");
        stubLockAcquired();
        when(evidenceSubmitApi.queryChainTxHash(BizType.GOODS_AUDIT, "CKC-20261006-1a2b3c")).thenReturn(Optional.empty());
        when(evidenceSubmitApi.submit(any(), anyString(), anyString(), anyString())).thenReturn("tx-abc");
        when(evidenceNodeDispatcher.route("goods:spu:audit:pass")).thenReturn(Optional.of(evidenceNodeHandler));
        record.setChainTxHash(null);
        record.setEvidenceState(State.WAIT);

        evidenceDomain.processOnChain();

        assertEquals("tx-abc", record.getChainTxHash());
        assertEquals("preset-hash", record.getContentHash());
        assertEquals(State.SUCCESS, record.getEvidenceState());
    }

    @Test
    @DisplayName("processOnChain: 无 handler(已下线节点) 告警但提交不回滚, 防记录卡死")
    void process_noHandler_stillCommits() {
        BlockEvidenceDTO record = waitingRecord();
        stubOnChainScan(record);
        record.setContentHash("preset-hash");
        stubLockAcquired();
        when(evidenceSubmitApi.queryChainTxHash(BizType.GOODS_AUDIT, "CKC-20261006-1a2b3c")).thenReturn(Optional.empty());
        when(evidenceSubmitApi.submit(any(), anyString(), anyString(), anyString())).thenReturn("tx-abc");
        when(evidenceNodeDispatcher.route("goods:spu:audit:pass")).thenReturn(Optional.empty());

        evidenceDomain.processOnChain();

        verify(evidenceRepository).update(EvidenceUpdate.success(100L, "preset-hash", "tx-abc"));
        verify(evidenceNodeHandler, never()).onChainSuccess(any());
    }

    /**
     * 桩上链提交失败 (经 processOnChain 触发内部 markFail 计数推进)
     */
    private void stubSubmitFails(BlockEvidenceDTO record, String reason) {
        record.setContentHash("preset-hash");
        stubOnChainScan(record);
        stubLockAcquired();
        when(evidenceSubmitApi.submit(any(), anyString(), anyString(), anyString()))
                .thenThrow(new IllegalStateException(reason));
    }

    @Test
    @DisplayName("markFail(经 processOnChain 触发): 未达重试上限留 CHAINING 等下轮 (重试零动账)")
    void markFail_belowThreshold_staysChaining() {
        BlockEvidenceDTO record = waitingRecord();
        stubSubmitFails(record, "boom");

        evidenceDomain.processOnChain();

        verify(evidenceRepository).update(failAdvance(State.CHAINING, "boom"));
        verify(chainAccountApi, never()).refundFee(anyLong(), anyInt(), anyLong(), anyString(), anyString());
    }

    @Test
    @DisplayName("markFail(经 processOnChain 触发): 达到重试上限置 FAIL 终态, 收费记录按 fee_cent 退款一次")
    void markFail_reachesThreshold_marksFailAndRefunds() {
        BlockEvidenceDTO record = waitingRecord();
        record.setRetryCount(2);
        record.setAccountId(66L);
        record.setAccountType(1);
        record.setFeeCent(100L);
        stubSubmitFails(record, "boom");
        when(evidenceRepository.find(100L, null, null, null)).thenReturn(record);
        when(evidenceRepository.update(eq(failAdvance(State.FAIL, "boom")))).thenReturn(true);

        evidenceDomain.processOnChain();

        verify(chainAccountApi).refundFee(eq(66L), eq(1), eq(100L), eq("CKC-20261006-1a2b3c"), anyString());
    }

    @Test
    @DisplayName("markFail(经 processOnChain 触发): 终态免费记录不退款")
    void markFail_reachesThreshold_free_noRefund() {
        BlockEvidenceDTO record = waitingRecord();
        record.setRetryCount(2);
        stubSubmitFails(record, "boom");
        when(evidenceRepository.find(100L, null, null, null)).thenReturn(record);
        when(evidenceRepository.update(eq(failAdvance(State.FAIL, "boom")))).thenReturn(true);

        evidenceDomain.processOnChain();

        verify(chainAccountApi, never()).refundFee(anyLong(), anyInt(), anyLong(), anyString(), anyString());
    }

    @Test
    @DisplayName("markFail(经 processOnChain 触发): 终态迁移未命中(并发重入)不退款, 守卫重复退款")
    void markFail_terminalUpdateMissed_noRefund() {
        BlockEvidenceDTO record = waitingRecord();
        record.setRetryCount(2);
        record.setAccountId(66L);
        record.setAccountType(1);
        record.setFeeCent(100L);
        stubSubmitFails(record, "boom");
        when(evidenceRepository.find(100L, null, null, null)).thenReturn(record);
        when(evidenceRepository.update(eq(failAdvance(State.FAIL, "boom")))).thenReturn(false);

        evidenceDomain.processOnChain();

        verify(chainAccountApi, never()).refundFee(anyLong(), anyInt(), anyLong(), anyString(), anyString());
    }

    @Test
    @DisplayName("pageByQuery: 丢弃前端注入的排序/账户/主键圈定, 固定排除待上链状态, 仅保留分页")
    void pageByQuery_stripsConditions_fixedStates() {
        EvidenceQuery query = new EvidenceQuery();
        query.reset();
        query.setSortField(List.of("id"));
        query.setAccountIdList(List.of(999L));
        query.setIdList(List.of(1L));

        evidenceDomain.pageByQuery(query);

        ArgumentCaptor<EvidenceQuery> captor = ArgumentCaptor.forClass(EvidenceQuery.class);
        verify(evidenceRepository).pageByQuery(captor.capture());
        EvidenceQuery fixed = captor.getValue();
        assertNull(fixed.getSortField());
        assertNull(fixed.getAccountIdList());
        assertNull(fixed.getIdList());
        // 上链中及以后: 排除待上链(WAIT), 其余状态全出
        assertEquals(State.WAIT, fixed.getExcludeState());
        assertNull(fixed.getEvidenceState());
        assertEquals(query.getPageNo(), fixed.getPageNo());
        assertEquals(query.getPageSize(), fixed.getPageSize());
    }

    @Test
    @DisplayName("manualRetry: 收费记录扣费后同步上链回填 SUCCESS, 不返还")
    void manualRetry_charged_deductsThenChains() {
        BlockEvidenceDTO record = failRecord();
        record.setContentHash("preset-hash");
        stubLockAcquired();
        when(evidenceRepository.find(100L, null, null, null)).thenReturn(record);
        when(chainAccountApi.deductFee(eq(66L), eq(1), eq(100L), eq("CKC-20261006-1a2b3c-MR"), anyString())).thenReturn(true);
        when(evidenceSubmitApi.queryChainTxHash(BizType.GOODS_AUDIT, "CKC-20261006-1a2b3c")).thenReturn(Optional.empty());
        when(evidenceSubmitApi.submit(any(), anyString(), anyString(), anyString())).thenReturn("tx-abc");

        evidenceDomain.manualRetry(100L);

        verify(evidenceRepository).update(EvidenceUpdate.success(100L, "preset-hash", "tx-abc"));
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
        when(evidenceRepository.find(100L, null, null, null)).thenReturn(record);
        when(evidenceSubmitApi.queryChainTxHash(BizType.GOODS_AUDIT, "CKC-20261006-1a2b3c")).thenReturn(Optional.empty());
        when(evidenceSubmitApi.submit(any(), anyString(), anyString(), anyString())).thenReturn("tx-abc");

        evidenceDomain.manualRetry(100L);

        verify(chainAccountApi, never()).deductFee(anyLong(), anyInt(), anyLong(), anyString(), anyString());
        verify(evidenceRepository).update(EvidenceUpdate.success(100L, "preset-hash", "tx-abc"));
    }

    @Test
    @DisplayName("manualRetry: 扣费失败(余额不足)抛费用不足, 钱未动留 FAIL 可充值后再点")
    void manualRetry_deductFails_throwsInsufficient() {
        BlockEvidenceDTO record = failRecord();
        stubLockAcquired();
        when(evidenceRepository.find(100L, null, null, null)).thenReturn(record);
        when(chainAccountApi.deductFee(eq(66L), eq(1), eq(100L), eq("CKC-20261006-1a2b3c-MR"), anyString())).thenReturn(false);

        BusinessException ex = assertThrows(BusinessException.class, () -> evidenceDomain.manualRetry(100L));

        assertTrue(ex.getMessage().contains("费用不足"));
        verify(evidenceSubmitApi, never()).submit(any(), anyString(), anyString(), anyString());
        verify(evidenceRepository, never()).update(argThat(EvidenceUpdate::isCountRetry));
        verify(chainAccountApi, never()).refundFee(anyLong(), anyInt(), anyLong(), anyString(), anyString());
    }

    @Test
    @DisplayName("manualRetry: 上链提交失败不返还不落失败原因(扣款靠事务回滚冲销) + 抛带原因业务异常")
    void manualRetry_submitFails_noRefundRollbackCoversDeduct() {
        BlockEvidenceDTO record = failRecord();
        record.setContentHash("preset-hash");
        stubLockAcquired();
        when(evidenceRepository.find(100L, null, null, null)).thenReturn(record);
        when(chainAccountApi.deductFee(eq(66L), eq(1), eq(100L), eq("CKC-20261006-1a2b3c-MR"), anyString())).thenReturn(true);
        when(evidenceSubmitApi.queryChainTxHash(BizType.GOODS_AUDIT, "CKC-20261006-1a2b3c")).thenReturn(Optional.empty());
        when(evidenceSubmitApi.submit(any(), anyString(), anyString(), anyString()))
                .thenThrow(new IllegalStateException("chain down"));

        BusinessException ex = assertThrows(BusinessException.class, () -> evidenceDomain.manualRetry(100L));

        assertTrue(ex.getMessage().contains("重新上链失败"));
        verify(chainAccountApi, never()).refundFee(anyLong(), anyInt(), anyLong(), anyString(), anyString());
        verify(evidenceRepository, never()).update(argThat(EvidenceUpdate::isCountRetry));
        verify(evidenceRepository, never()).update(argThat(u -> u.getTarget() == State.SUCCESS));
    }

    @Test
    @DisplayName("manualRetry: 状态非 FAIL(上链中/已上链)拒绝, 不动账")
    void manualRetry_stateNotFail_rejected() {
        BlockEvidenceDTO record = failRecord();
        record.setEvidenceState(State.CHAINING);
        stubLockAcquired();
        when(evidenceRepository.find(100L, null, null, null)).thenReturn(record);

        assertThrows(BusinessException.class, () -> evidenceDomain.manualRetry(100L));

        verify(chainAccountApi, never()).deductFee(anyLong(), anyInt(), anyLong(), anyString(), anyString());
        verify(evidenceSubmitApi, never()).submit(any(), anyString(), anyString(), anyString());
    }

    @Test
    @DisplayName("manualRetry: 锁被占(双击/任务侧并发)拒绝, 提示勿重复提交")
    void manualRetry_lockHeld_throwsBusy() throws InterruptedException {
        BlockEvidenceDTO record = failRecord();
        when(evidenceRepository.find(100L, null, null, null)).thenReturn(record);
        when(redissonClient.getLock(anyString())).thenReturn(rLock);
        when(rLock.tryLock(eq(0L), eq(60L), any(TimeUnit.class))).thenReturn(false);

        assertThrows(BusinessException.class, () -> evidenceDomain.manualRetry(100L));

        verify(chainAccountApi, never()).deductFee(anyLong(), anyInt(), anyLong(), anyString(), anyString());
        verify(rLock, never()).unlock();
    }

    @Test
    @DisplayName("verify: 链上 hash 与本地回执一致, CAS 推进已核验并返回核验结果")
    void verify_hashMatches_marksVerified() {
        BlockEvidenceDTO record = successRecord();
        when(evidenceRepository.find(100L, null, null, null)).thenReturn(record);
        when(evidenceSubmitApi.queryChainTxHash(BizType.GOODS_AUDIT, "CKC-20261006-1a2b3c"))
                .thenReturn(Optional.of("tx-abc"));

        EvidenceVerifyDTO result = evidenceDomain.verify(100L);

        verify(evidenceRepository).update(new EvidenceUpdate().setId(100L).setExpect(State.SUCCESS).setTarget(State.VERIFIED));
        verify(evidenceRepository).saveVerifyLog(record);
        assertEquals("CKC-20261006-1a2b3c", result.getEvidenceNo());
        assertEquals("商品审核通过", result.getBizTypeDesc());
        assertEquals("tx-abc", result.getChainTxHash());
    }

    @Test
    @DisplayName("verify: 已核验记录重复核验为查询语义, 直接回显不回查链")
    void verify_alreadyVerified_querySemantics() {
        BlockEvidenceDTO record = successRecord();
        record.setEvidenceState(State.VERIFIED);
        when(evidenceRepository.find(100L, null, null, null)).thenReturn(record);

        EvidenceVerifyDTO result = evidenceDomain.verify(100L);

        assertEquals("CKC-20261006-1a2b3c", result.getEvidenceNo());
        assertEquals("tx-abc", result.getChainTxHash());
        verify(evidenceRepository).saveVerifyLog(record);
        verify(evidenceSubmitApi, never()).queryChainTxHash(any(), anyString());
        verify(evidenceRepository, never()).update(any());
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
    @DisplayName("listRecentChained: 平台账号即使带 accountId 也查全量 (圈定参数透传 null)")
    void listRecentChained_platform_ignoresOwnScope() {
        loginAs(9L, AccountEnum.Identity.PLATFORM);

        evidenceDomain.listRecentChained();

        verify(evidenceRepository).listRecentChained(10, null, null);
    }

    @Test
    @DisplayName("listRecentChained: 无登录态回空列表, 不触仓储")
    void listRecentChained_noLogin_returnsEmpty() {
        SecurityContextHolder.remove();

        List<BlockEvidenceDTO> result = evidenceDomain.listRecentChained();

        assertTrue(result.isEmpty());
        verifyNoInteractions(evidenceRepository);
    }

    @Test
    @DisplayName("listRecentVerifyLogs: 平台账号即使带 accountId 也查全量 (圈定参数透传 null)")
    void listRecentVerifyLogs_platform_ignoresOwnScope() {
        loginAs(9L, AccountEnum.Identity.PLATFORM);

        evidenceDomain.listRecentVerifyLogs();

        verify(evidenceRepository).listRecentVerifyLogs(10, null, null);
    }

    @Test
    @DisplayName("listRecentVerifyLogs: 无登录态回空列表, 不触仓储")
    void listRecentVerifyLogs_noLogin_returnsEmpty() {
        SecurityContextHolder.remove();

        List<EvidenceVerifyLogDTO> result = evidenceDomain.listRecentVerifyLogs();

        assertTrue(result.isEmpty());
        verifyNoInteractions(evidenceRepository);
    }

    @Test
    @DisplayName("verify: 存证编号不存在, 抛业务异常")
    void verify_recordMissing_throws() {
        when(evidenceRepository.find(100L, null, null, null)).thenReturn(null);

        assertThrows(BusinessException.class, () -> evidenceDomain.verify(100L));

        verify(evidenceSubmitApi, never()).queryChainTxHash(any(), anyString());
        verify(evidenceRepository, never()).update(any());
    }

    @Test
    @DisplayName("verify: 非已上链状态拒绝, 不回查链")
    void verify_stateNotSuccess_rejected() {
        BlockEvidenceDTO record = failRecord();
        when(evidenceRepository.find(100L, null, null, null)).thenReturn(record);

        assertThrows(BusinessException.class, () -> evidenceDomain.verify(100L));

        verify(evidenceSubmitApi, never()).queryChainTxHash(any(), anyString());
        verify(evidenceRepository, never()).update(any());
    }

    @Test
    @DisplayName("verify: 链上未查到该存证, 核验失败保持已上链")
    void verify_chainMissing_throws() {
        BlockEvidenceDTO record = successRecord();
        when(evidenceRepository.find(100L, null, null, null)).thenReturn(record);
        when(evidenceSubmitApi.queryChainTxHash(BizType.GOODS_AUDIT, "CKC-20261006-1a2b3c"))
                .thenReturn(Optional.empty());

        BusinessException ex = assertThrows(BusinessException.class, () -> evidenceDomain.verify(100L));

        assertTrue(ex.getMessage().contains("链上未查到"));
        verify(evidenceRepository, never()).update(any());
        verify(evidenceRepository, never()).saveVerifyLog(any());
    }

    @Test
    @DisplayName("verify: 链上 hash 与本地回执不一致, 核验失败保持已上链")
    void verify_hashMismatch_throws() {
        BlockEvidenceDTO record = successRecord();
        when(evidenceRepository.find(100L, null, null, null)).thenReturn(record);
        when(evidenceSubmitApi.queryChainTxHash(BizType.GOODS_AUDIT, "CKC-20261006-1a2b3c"))
                .thenReturn(Optional.of("tx-other"));

        BusinessException ex = assertThrows(BusinessException.class, () -> evidenceDomain.verify(100L));

        assertTrue(ex.getMessage().contains("不一致"));
        verify(evidenceRepository, never()).update(any());
        verify(evidenceRepository, never()).saveVerifyLog(any());
    }

    @Test
    @DisplayName("verify: 记录缺链上交易 hash, 拒绝核验")
    void verify_noLocalHash_rejected() {
        BlockEvidenceDTO record = successRecord();
        record.setChainTxHash(null);
        when(evidenceRepository.find(100L, null, null, null)).thenReturn(record);

        assertThrows(BusinessException.class, () -> evidenceDomain.verify(100L));

        verify(evidenceSubmitApi, never()).queryChainTxHash(any(), anyString());
        verify(evidenceRepository, never()).update(any());
    }

    /* -------------- 数据权限 (12-evidence-data-permission) -------------- */

    @Test
    @DisplayName("数据权限 pageQuery: 非平台强制圈定自己 accountId, 覆写前端注入的 accountIdList")
    void pageQuery_nonPlatform_forcesOwnAccountId() {
        loginAs(66L, AccountEnum.Identity.SUPPLIER);
        EvidenceQuery query = new EvidenceQuery();
        query.setAccountIdList(List.of(999L));

        evidenceDomain.pageByQuery(query);

        ArgumentCaptor<EvidenceQuery> captor = ArgumentCaptor.forClass(EvidenceQuery.class);
        verify(evidenceRepository).pageByQuery(captor.capture());
        assertEquals(List.of(66L), captor.getValue().getAccountIdList());
        // 非平台按 身份换算的客户类型 圈定 (SUPPLIER → 1), 双条件与 recentChained 口径一致
        assertEquals(1, captor.getValue().getAccountType());
    }

    @Test
    @DisplayName("数据权限 pageQuery: 无登录态回空分页, 不落仓储")
    void pageQuery_noLogin_emptyPage() {
        SecurityContextHolder.remove();
        EvidenceQuery query = new EvidenceQuery();

        IPage<BlockEvidenceDTO> page = evidenceDomain.pageByQuery(query);

        assertEquals(0, page.getTotal());
        verify(evidenceRepository, never()).pageByQuery(any());
    }

    @Test
    @DisplayName("数据权限 pageQuery: 平台不带账户圈定查全量, 仅保留分页与状态圈定")
    void pageQuery_platform_fullScope() {
        loginAs(66L, AccountEnum.Identity.PLATFORM);
        EvidenceQuery query = new EvidenceQuery();
        query.setAccountIdList(List.of(999L));

        evidenceDomain.pageByQuery(query);

        ArgumentCaptor<EvidenceQuery> captor = ArgumentCaptor.forClass(EvidenceQuery.class);
        verify(evidenceRepository).pageByQuery(captor.capture());
        assertNull(captor.getValue().getAccountIdList());
        assertNull(captor.getValue().getAccountType());
        // 平台同样只出「上链中及以后」: 排除 WAIT
        assertEquals(State.WAIT, captor.getValue().getExcludeState());
    }

    @Test
    @DisplayName("数据权限 manualRetry: 非平台重试非本人记录报「存证记录不存在」, 不消耗分布式锁")
    void manualRetry_notOwn_throwsNotFound() {
        loginAs(77L, AccountEnum.Identity.SUPPLIER);
        // failRecord accountId=66, 登录人 77 → 越权
        when(evidenceRepository.find(100L, null, null, null)).thenReturn(failRecord());

        BusinessException ex = assertThrows(BusinessException.class, () -> evidenceDomain.manualRetry(100L));

        assertEquals("存证记录不存在", ex.getMessage());
        verify(redissonClient, never()).getLock(anyString());
        verify(chainAccountApi, never()).deductFee(anyLong(), anyInt(), anyLong(), anyString(), anyString());
    }

    @Test
    @DisplayName("数据权限 manualRetry: 非平台重试本人记录放行, 走原重试链路")
    void manualRetry_ownRecord_proceeds() {
        loginAs(66L, AccountEnum.Identity.SUPPLIER);
        BlockEvidenceDTO record = failRecord();
        record.setContentHash("preset-hash");
        stubLockAcquired();
        when(evidenceRepository.find(100L, null, null, null)).thenReturn(record);
        when(chainAccountApi.deductFee(eq(66L), eq(1), eq(100L), eq("CKC-20261006-1a2b3c-MR"), anyString())).thenReturn(true);
        when(evidenceSubmitApi.queryChainTxHash(BizType.GOODS_AUDIT, "CKC-20261006-1a2b3c")).thenReturn(Optional.empty());
        when(evidenceSubmitApi.submit(any(), anyString(), anyString(), anyString())).thenReturn("tx-abc");

        evidenceDomain.manualRetry(100L);

        verify(evidenceRepository).update(EvidenceUpdate.success(100L, "preset-hash", "tx-abc"));
    }

    @Test
    @DisplayName("数据权限 verify: 非平台核验非本人记录报「存证记录不存在」, 无核验副作用")
    void verify_notOwn_throwsNoSideEffect() {
        loginAs(77L, AccountEnum.Identity.SUPPLIER);
        // successRecord 未设 accountId, 与登录人 77 不匹配 → 越权
        when(evidenceRepository.find(100L, null, null, null)).thenReturn(successRecord());

        BusinessException ex = assertThrows(BusinessException.class, () -> evidenceDomain.verify(100L));

        assertEquals("存证记录不存在", ex.getMessage());
        verify(evidenceSubmitApi, never()).queryChainTxHash(any(), anyString());
        verify(evidenceRepository, never()).update(any());
        verify(evidenceRepository, never()).saveVerifyLog(any());
    }

    @Test
    @DisplayName("数据权限 verify: 平台核验任意记录放行")
    void verify_platform_proceeds() {
        loginAs(77L, AccountEnum.Identity.PLATFORM);
        BlockEvidenceDTO record = successRecord();
        when(evidenceRepository.find(100L, null, null, null)).thenReturn(record);
        when(evidenceSubmitApi.queryChainTxHash(BizType.GOODS_AUDIT, "CKC-20261006-1a2b3c"))
                .thenReturn(Optional.of("tx-abc"));

        EvidenceVerifyDTO result = evidenceDomain.verify(100L);

        verify(evidenceRepository).update(new EvidenceUpdate().setId(100L).setExpect(State.SUCCESS).setTarget(State.VERIFIED));
        verify(evidenceRepository).saveVerifyLog(record);
        assertEquals("CKC-20261006-1a2b3c", result.getEvidenceNo());
    }
}
