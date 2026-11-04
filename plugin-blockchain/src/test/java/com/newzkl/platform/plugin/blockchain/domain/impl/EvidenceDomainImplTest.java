package com.newzkl.platform.plugin.blockchain.domain.impl;

import cn.hutool.crypto.SecureUtil;
import com.baomidou.mybatisplus.core.metadata.IPage;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.newzkl.platform.base.common.core.model.constants.TokenConstants;
import com.newzkl.platform.base.common.core.utils.spring.SecurityContextHolder;
import com.newzkl.platform.base.common.ddd.model.enums.account.AccountEnum;
import com.newzkl.platform.plugin.blockchain.domain.EvidenceNoGenerator;
import com.newzkl.platform.plugin.blockchain.domain.adapt.repository.EvidenceRepository;
import com.newzkl.platform.plugin.blockchain.domain.adapt.api.ChainAccountApi;
import com.newzkl.platform.plugin.blockchain.domain.adapt.api.EvidenceSubmitApi;
import com.newzkl.platform.plugin.blockchain.domain.adapt.api.BlockchainConfigApi;
import com.newzkl.platform.plugin.blockchain.domain.adapt.handler.EvidenceNodeHandler;
import com.newzkl.platform.plugin.blockchain.facade.model.BlockchainConfigVO;
import com.newzkl.platform.plugin.blockchain.model.dto.BlockEvidenceDTO;
import com.newzkl.platform.plugin.blockchain.model.dto.EvidenceVerifyDTO;
import com.newzkl.platform.plugin.blockchain.model.dto.EvidenceVerifyLogDTO;
import com.newzkl.platform.plugin.blockchain.model.enums.DeductResult;
import com.newzkl.platform.base.common.ddd.model.enums.blockchain.BlockchainEnum.BizType;
import com.newzkl.platform.base.common.ddd.model.enums.blockchain.BlockchainEnum.State;
import com.newzkl.platform.base.common.core.model.exception.BusinessException;
import com.newzkl.platform.base.common.core.model.exception.PlatformException;
import com.newzkl.platform.base.common.core.mq.domain.LocalMessageDomain;
import com.newzkl.platform.base.common.core.mq.infrastructure.config.MQProperties;
import com.newzkl.platform.base.common.core.mq.infrastructure.producer.AbstractMQProducer;
import com.newzkl.platform.base.common.core.mq.infrastructure.producer.AbstractMQTransactionProducer;
import com.newzkl.platform.base.common.core.mq.infrastructure.utils.MQUtil;
import com.newzkl.platform.plugin.blockchain.model.query.EvidenceQuery;
import com.newzkl.platform.plugin.blockchain.model.update.EvidenceUpdate;
import org.apache.rocketmq.client.producer.DefaultMQProducer;
import org.apache.rocketmq.client.producer.SendResult;
import org.apache.rocketmq.common.message.Message;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.dao.DuplicateKeyException;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.TransactionDefinition;
import org.springframework.transaction.TransactionStatus;
import org.springframework.transaction.support.TransactionSynchronization;
import org.springframework.transaction.support.TransactionSynchronizationManager;
import org.springframework.transaction.support.TransactionTemplate;

import java.lang.reflect.Field;
import java.lang.reflect.Method;
import java.util.List;
import java.util.Optional;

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
import static org.mockito.Mockito.lenient;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

/**
 * {@code EvidenceDomainImpl} 行为测试
 *
 * <p>纯 JUnit 5 + Mockito, 不启动 Spring 容器, 不连数据库;
 * 事务用空实现 TransactionManager, 只验证事务内动作的编排顺序;
 * 分布式锁由 {@code @DistributedLock} 切面接管, 单测经自代理桩 ({@code ObjectProvider})
 * 模拟: 正常编排返回真实实例, 争锁场景抛 {@code PlatformException}(锁占用文案);
 * 扣费段用例覆盖 收费推进 / 余额不足终态失败 / 免费零动账 / CAS 重入跳过;
 * 上链段零动账, 退款仅发生在 markFail 终态</p>
 *
 * @author noah
 */
@ExtendWith(MockitoExtension.class)
@DisplayName("存证领域: 幂等落库 + 扣费段 + 预查上链 + 事务提交 + 失败重试终态退款")
class EvidenceDomainImplTest {

    private static final String LOCK_HELD_MSG = "存证记录处理中";

    private static final String FAIL_REASON_INSUFFICIENT = "上链失败: 费用不足, 请充值后重试";

    private static final String FAIL_REASON_DEDUCT_UNKNOWN = "扣费动账结果未知, 待对账确认后人工处理";

    /**
     * 测试摘要原文
     */
    private static final String TEST_SUMMARY = "preset-summary";

    /**
     * 测试摘要 sha256 (生产 onChainOne 按已落库 contentHash 提交, 存量 NULL 行兜底现算)
     */
    private static final String TEST_SUMMARY_HASH = SecureUtil.sha256(TEST_SUMMARY);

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
    private EvidenceNoGenerator evidenceNoGenerator;

    /**
     * 自代理桩: 扫描循环经 self.getObject() 调用加锁方法, 正常场景返回真实实例 (单测无切面直达编排)
     */
    @Mock
    private ObjectProvider<EvidenceDomainImpl> self;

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
        evidenceDomain = new EvidenceDomainImpl(evidenceRepository, evidenceSubmitApi, evidenceNoGenerator,
                evidenceNodeDispatcher, blockchainConfigApi, chainAccountApi, self, noopTxManager);
        // 激活事务同步器: onChainSuccess 内 registerSynchronization(afterCommit) 要求同步已激活
        TransactionSynchronizationManager.initSynchronization();
    }

    @AfterEach
    void tearDown() {
        // 清事务同步器与登录态, 防线程变量跨用例残留
        if (TransactionSynchronizationManager.isSynchronizationActive()) {
            TransactionSynchronizationManager.clearSynchronization();
        }
        SecurityContextHolder.remove();
    }

    /**
     * 桩自代理返回真实实例 (锁注解在单测中不生效, 直达真实编排)
     */
    private void stubSelf() {
        when(self.getObject()).thenReturn(evidenceDomain);
    }

    /**
     * 桩自代理抛锁占用异常, 模拟 DistributedLock 切面多实例争锁时的行为
     * (用 (code, message) 构造器保留文案; 切面现走的 (ErrorCode, msg...) 构造器经 format 丢弃自定义文案, 待切面侧修复)
     */
    private void stubLockHeld() {
        when(self.getObject()).thenThrow(new PlatformException(500, LOCK_HELD_MSG));
    }

    /**
     * 设置登录态 (TTL 线程变量): 数据权限用例自设身份覆盖 setUp 的默认平台态
     */
    private void loginAs(Long accountId, AccountEnum.Identity identity) {
        SecurityContextHolder.set(TokenConstants.DETAILS_IDENTITY, String.valueOf(identity.getCode()));
        if (accountId != null) {
            // SecurityUtils.getAccountId 按 String 取, 存 Long 会 CCE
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
    @DisplayName("preEvidence: 首次落库返回 true, 存证编号落库即生成, clientId 与摘要 hash 创建即落")
    void preEvidence_firstInsert_returnsTrue() {
        BlockEvidenceDTO record = waitingRecord();
        record.setEvidenceNo(null);
        record.setSummary(TEST_SUMMARY);
        when(evidenceRepository.find(null, BizType.GOODS_AUDIT, "9527", null))
                .thenReturn(null);
        when(evidenceRepository.create(any(BlockEvidenceDTO.class))).thenReturn(1L);
        when(evidenceSubmitApi.clientId()).thenReturn("ckc");
        when(evidenceNoGenerator.generate("ckc")).thenReturn("CKC-20260807-002153");

        boolean inserted = evidenceDomain.preEvidence(record);

        assertTrue(inserted);
        assertEquals(State.WAIT, record.getEvidenceState());
        String evidenceNo = record.getEvidenceNo();
        assertNotNull(evidenceNo);
        assertEquals("CKC-20260807-002153", evidenceNo);
        // clientId 与内容摘要创建即落库 (全行可溯来源, 失败行也有 hash 可对账)
        assertEquals("ckc", record.getClientId());
        assertEquals(TEST_SUMMARY_HASH, record.getContentHash());
        verify(evidenceRepository).create(record);
    }

    @Test
    @DisplayName("preEvidence: (bizType,bizNo) 已存在返回 false 且不重复插入")
    void preEvidence_alreadyExists_returnsFalseAndSkips() {
        BlockEvidenceDTO record = waitingRecord();
        when(evidenceSubmitApi.clientId()).thenReturn("ckc");
        when(evidenceNoGenerator.generate("ckc")).thenReturn("CKC-20260807-002153");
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
        when(evidenceNoGenerator.generate("ckc")).thenReturn("CKC-20260807-002153");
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
        when(evidenceNoGenerator.generate("ckc")).thenReturn("CKC-20260807-002153");
        when(evidenceRepository.create(any(BlockEvidenceDTO.class)))
                .thenThrow(new IllegalStateException("db down"));

        assertThrows(IllegalStateException.class, () -> evidenceDomain.preEvidence(record));
    }

    @Test
    @DisplayName("processOnChain: 链上预查不存在才提交, 以 evidenceNo 为链侧幂等键")
    void process_notOnChain_submitsThenCommits() {
        BlockEvidenceDTO record = waitingRecord();
        stubOnChainScan(record);
        stubSelf();
        when(evidenceSubmitApi.queryChainTxHash(BizType.GOODS_AUDIT, "CKC-20261006-1a2b3c")).thenReturn(Optional.empty());
        when(evidenceSubmitApi.submit(eq(BizType.GOODS_AUDIT), eq("CKC-20261006-1a2b3c"), eq(TEST_SUMMARY_HASH), anyString()))
                .thenReturn("tx-abc");
        record.setSummary(TEST_SUMMARY);

        evidenceDomain.processOnChain();

        ArgumentCaptor<String> metaCaptor = ArgumentCaptor.forClass(String.class);
        verify(evidenceSubmitApi).submit(eq(BizType.GOODS_AUDIT), eq("CKC-20261006-1a2b3c"), eq(TEST_SUMMARY_HASH), metaCaptor.capture());
        assertTrue(metaCaptor.getValue().contains("\"bizType\":1"));
        assertTrue(metaCaptor.getValue().contains("\"bizNode\":\"GOODS_AUDIT\""));
        assertTrue(metaCaptor.getValue().contains("\"event\":\"goods:spu:audit:pass\""));

        // 事务提交: 回填 SUCCESS(重试清零) + 节点后置业务冗余
        verify(evidenceRepository).update(EvidenceUpdate.success(100L, TEST_SUMMARY_HASH, "tx-abc"));
        // 未配置价格 = 免费上链, 不动账
        verify(chainAccountApi, never()).deductFee(anyLong(), anyInt(), anyLong(), anyString(), anyString());
    }

    @Test
    @DisplayName("processOnChain: 已落库的摘要 hash 直接复用提交链侧 (与库内一致), 不重算")
    void process_precomputedHash_reused() {
        BlockEvidenceDTO record = waitingRecord();
        stubOnChainScan(record);
        stubSelf();
        record.setContentHash(TEST_SUMMARY_HASH);
        when(evidenceSubmitApi.queryChainTxHash(BizType.GOODS_AUDIT, "CKC-20261006-1a2b3c")).thenReturn(Optional.empty());
        when(evidenceSubmitApi.submit(any(), anyString(), anyString(), anyString())).thenReturn("tx-abc");

        evidenceDomain.processOnChain();

        // record 未设 summary, 提交 hash 来自已落库 contentHash 而非现算
        verify(evidenceSubmitApi).submit(eq(BizType.GOODS_AUDIT), eq("CKC-20261006-1a2b3c"), eq(TEST_SUMMARY_HASH), anyString());
        verify(evidenceRepository).update(EvidenceUpdate.success(100L, TEST_SUMMARY_HASH, "tx-abc"));
    }

    @Test
    @DisplayName("processOnChain: 链上已存在(中断窗口)直接取回交易 hash, 不重复上链")
    void process_alreadyOnChain_skipsSubmit() {
        BlockEvidenceDTO record = waitingRecord();
        stubOnChainScan(record);
        stubSelf();
        record.setSummary(TEST_SUMMARY);
        when(evidenceSubmitApi.queryChainTxHash(BizType.GOODS_AUDIT, "CKC-20261006-1a2b3c"))
                .thenReturn(Optional.of("tx-abc"));

        evidenceDomain.processOnChain();

        verify(evidenceSubmitApi, never()).submit(any(), anyString(), anyString(), anyString());
        verify(evidenceRepository).update(EvidenceUpdate.success(100L, TEST_SUMMARY_HASH, "tx-abc"));
    }

    @Test
    @DisplayName("processOnChain: 上链段零动账 (费用已在扣费段扣过, 不扣不退)")
    void process_charged_noLedgerOps() {
        BlockEvidenceDTO record = waitingRecord();
        stubOnChainScan(record);
        stubSelf();
        record.setSummary(TEST_SUMMARY);
        record.setAccountId(66L);
        record.setAccountType(1);
        record.setFeeCent(100L);
        when(evidenceSubmitApi.queryChainTxHash(BizType.GOODS_AUDIT, "CKC-20261006-1a2b3c")).thenReturn(Optional.empty());
        when(evidenceSubmitApi.submit(any(), anyString(), anyString(), anyString())).thenReturn("tx-abc");

        evidenceDomain.processOnChain();

        verify(evidenceSubmitApi).submit(any(), anyString(), anyString(), anyString());
        verify(chainAccountApi, never()).deductFee(anyLong(), anyInt(), anyLong(), anyString(), anyString());
        verify(chainAccountApi, never()).refundFee(anyLong(), anyInt(), anyLong(), anyString(), anyString());
        verify(evidenceRepository).update(EvidenceUpdate.success(100L, TEST_SUMMARY_HASH, "tx-abc"));
    }

    @Test
    @DisplayName("processCharge: 收费记录 CAS 推进上链中并扣费, 不置失败")
    void chargeWaiting_charged_advancesAndDeducts() {
        BlockEvidenceDTO record = waitingRecord();
        record.setAccountId(66L);
        record.setAccountType(1);
        stubChargedConfig();
        stubSelf();
        when(evidenceRepository.pageByQuery(argThat(q -> q.getEvidenceState() == State.WAIT))).thenReturn(statePage(record));
        when(evidenceRepository.update(eq(chargeAdvance(100L)))).thenReturn(true);
        when(chainAccountApi.deductFee(eq(66L), eq(1), eq(100L), eq("CKC-20261006-1a2b3c"), anyString())).thenReturn(DeductResult.SUCCESS);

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
        stubSelf();
        when(evidenceRepository.pageByQuery(argThat(q -> q.getEvidenceState() == State.WAIT))).thenReturn(statePage(record));
        when(evidenceRepository.update(eq(chargeAdvance(100L)))).thenReturn(true);
        when(chainAccountApi.deductFee(eq(66L), eq(1), eq(100L), eq("CKC-20261006-1a2b3c"), anyString())).thenReturn(DeductResult.INSUFFICIENT);

        evidenceDomain.processCharge();
        verify(evidenceRepository).update(failAdvance(State.FAIL, FAIL_REASON_INSUFFICIENT));
    }

    @Test
    @DisplayName("processCharge: 扣费动账结果未知(UNKNOWN)置 FAIL 写对账文案, 不计重试")
    void chargeWaiting_deductUnknown_marksFailWithoutRetryCount() {
        BlockEvidenceDTO record = waitingRecord();
        record.setAccountId(66L);
        record.setAccountType(1);
        stubChargedConfig();
        stubSelf();
        when(evidenceRepository.pageByQuery(argThat(q -> q.getEvidenceState() == State.WAIT))).thenReturn(statePage(record));
        when(evidenceRepository.update(eq(chargeAdvance(100L)))).thenReturn(true);
        when(chainAccountApi.deductFee(eq(66L), eq(1), eq(100L), eq("CKC-20261006-1a2b3c"), anyString())).thenReturn(DeductResult.UNKNOWN);

        evidenceDomain.processCharge();
        // UNKNOWN 不计重试 (重试无意义且危险), 期望 countRetry=false
        verify(evidenceRepository).update(new EvidenceUpdate().setId(100L)
                .setTarget(State.FAIL).setFailReason(FAIL_REASON_DEDUCT_UNKNOWN).setCountRetry(false));
        verify(evidenceRepository, never()).update(argThat(EvidenceUpdate::isCountRetry));
    }

    @Test
    @DisplayName("processCharge: 免费(未配价/缺账户)直接推进零动账")
    void chargeWaiting_free_advancesWithoutLedger() {
        BlockEvidenceDTO record = waitingRecord();
        when(blockchainConfigApi.queryConfig()).thenReturn(new BlockchainConfigVO());
        stubSelf();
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
        stubSelf();
        when(evidenceRepository.pageByQuery(argThat(q -> q.getEvidenceState() == State.WAIT))).thenReturn(statePage(record));
        when(evidenceRepository.update(eq(chargeAdvance(100L)))).thenReturn(false);

        evidenceDomain.processCharge();
        verify(chainAccountApi, never()).deductFee(anyLong(), anyInt(), anyLong(), anyString(), anyString());
    }

    @Test
    @DisplayName("processCharge: 锁被其它实例占用跳过该条不扣费, 不中断本轮")
    void chargeWaiting_lockHeldElsewhere_skipsRecord() {
        BlockEvidenceDTO record = waitingRecord();
        record.setAccountId(66L);
        record.setAccountType(1);
        stubLockHeld();
        when(evidenceRepository.pageByQuery(argThat(q -> q.getEvidenceState() == State.WAIT))).thenReturn(statePage(record));

        evidenceDomain.processCharge();
        verify(evidenceRepository, never()).update(any(EvidenceUpdate.class));
        verify(chainAccountApi, never()).deductFee(anyLong(), anyInt(), anyLong(), anyString(), anyString());
    }

    @Test
    @DisplayName("processOnChain: 上链提交失败内聚处理 —— markFail 计数留 CHAINING, 不上抛 (重试零动账, 退款只在终态)")
    void process_submitFails_marksFailAndReturnsFalse() {
        BlockEvidenceDTO record = waitingRecord();
        stubOnChainScan(record);
        stubSelf();
        record.setSummary(TEST_SUMMARY);
        record.setAccountId(66L);
        record.setAccountType(1);
        record.setFeeCent(100L);
        when(evidenceSubmitApi.queryChainTxHash(BizType.GOODS_AUDIT, "CKC-20261006-1a2b3c")).thenReturn(Optional.empty());
        when(evidenceSubmitApi.submit(any(), anyString(), anyString(), anyString()))
                .thenThrow(new IllegalStateException("chain down"));

        evidenceDomain.processOnChain();

        verify(evidenceRepository).update(failAdvance(State.CHAINING, "chain down"));
        verify(chainAccountApi, never()).refundFee(anyLong(), anyInt(), anyLong(), anyString(), anyString());
        verify(evidenceRepository, never()).update(argThat(u -> u.getTarget() == State.SUCCESS));
    }

    @Test
    @DisplayName("processOnChain: 其它实例已加锁, 跳过该条不 markFail 不碰链, 不中断本轮")
    void process_lockHeldElsewhere_skips() {
        stubOnChainScan(waitingRecord());
        stubLockHeld();

        evidenceDomain.processOnChain();

        verify(evidenceSubmitApi, never()).queryChainTxHash(any(), anyString());
        verify(evidenceRepository, never()).update(any(EvidenceUpdate.class));
    }

    @Test
    @DisplayName("processOnChain: 事务提交内按 bizType 反查事件路由 handler 调 onChainSuccess(业务冗余)")
    void process_commit_routesHandlerOnSuccess() {
        BlockEvidenceDTO record = waitingRecord();
        stubOnChainScan(record);
        stubSelf();
        record.setSummary(TEST_SUMMARY);
        when(evidenceSubmitApi.queryChainTxHash(BizType.GOODS_AUDIT, "CKC-20261006-1a2b3c")).thenReturn(Optional.empty());
        when(evidenceSubmitApi.submit(any(), anyString(), anyString(), anyString())).thenReturn("tx-abc");
        when(evidenceNodeDispatcher.route("goods:spu:audit:pass")).thenReturn(Optional.of(evidenceNodeHandler));

        evidenceDomain.processOnChain();

        verify(evidenceNodeHandler).onChainSuccess(record);
    }

    @Test
    @DisplayName("onChainSuccess 事件投递: 事务提交触发框架登记的真实投递, 事件须在事务体内登记(防 afterCommit 内二次登记被吞)")
    void process_commit_dispatchesOnChainEventAfterCommit() throws Exception {
        BlockEvidenceDTO record = waitingRecord();
        stubOnChainScan(record);
        stubSelf();
        record.setSummary(TEST_SUMMARY);
        when(evidenceSubmitApi.queryChainTxHash(BizType.GOODS_AUDIT, "CKC-20261006-1a2b3c")).thenReturn(Optional.empty());
        when(evidenceSubmitApi.submit(any(), anyString(), anyString(), anyString())).thenReturn("tx-abc");
        when(evidenceNodeDispatcher.route("goods:spu:audit:pass")).thenReturn(Optional.of(evidenceNodeHandler));

        // 注入 MQUtil 静态依赖: mock 纯投递者 + 真实事务投递编排, 对齐生产装配
        LocalMessageDomain localMessageDomain = mock(LocalMessageDomain.class);
        lenient().when(localMessageDomain.preSave(any(), any())).thenReturn(1L);
        DefaultMQProducer rocketProducer = mock(DefaultMQProducer.class);
        lenient().when(rocketProducer.send(any(Message.class))).thenReturn(new SendResult());
        AbstractMQProducer producer = new AbstractMQProducer();
        producer.setProducer(rocketProducer);
        injectProducerFields(producer, localMessageDomain);
        injectMqUtilStatics(producer, new AbstractMQTransactionProducer(producer));
        // MQProperties.topic 为 Spring 配置绑定静态量, 单测手动对齐生产值 (默认 topic = 应用名)
        MQProperties.topic = "scm";
        // 模拟真实事务: TransactionTemplate 执行期间 actualTransactionActive=true (生产由事务管理器置位)
        TransactionSynchronizationManager.setActualTransactionActive(true);
        try {
            evidenceDomain.processOnChain();

            // 模拟 Spring 提交: 按快照逐个触发 afterCommit (与 TransactionSynchronizationUtils 一致)
            for (TransactionSynchronization sync : TransactionSynchronizationManager.getSynchronizations()) {
                sync.afterCommit();
            }

            // 提交后应真实投递; 事件若挂在 afterCommit 内再发 MQUtil, 会二次登记进已执行完的快照, dispatch 永不触发
            verify(rocketProducer).send(any(Message.class));
        } finally {
            MQProperties.topic = null;
            TransactionSynchronizationManager.setActualTransactionActive(false);
            injectMqUtilStatics(null, null);
        }
    }

    /**
     * 反射注入 {@link AbstractMQProducer} 的本地消息域依赖 (无 setter, 仅为 Spring 装配服务)
     */
    private void injectProducerFields(AbstractMQProducer producer, LocalMessageDomain localMessageDomain) throws Exception {
        Field field = AbstractMQProducer.class.getDeclaredField("localMessageDomain");
        field.setAccessible(true);
        field.set(producer, localMessageDomain);
    }

    /**
     * 反射注入/清空 MQUtil 静态生产者依赖 (私有 setter 仅为 Spring 装配服务, 用后须清防跨用例污染)
     */
    private void injectMqUtilStatics(AbstractMQProducer producer, AbstractMQTransactionProducer transactionProducer) throws Exception {
        MQUtil mqUtil = new MQUtil();
        Method p = MQUtil.class.getDeclaredMethod("setProducer", AbstractMQProducer.class);
        p.setAccessible(true);
        p.invoke(mqUtil, producer);
        Method t = MQUtil.class.getDeclaredMethod("setTransactionProducer", AbstractMQTransactionProducer.class);
        t.setAccessible(true);
        t.invoke(mqUtil, transactionProducer);
    }

    @Test
    @DisplayName("processOnChain: 分发 onChainSuccess 前回填内存 record (chainTxHash/contentHash/SUCCESS), handler 可读链上结果")
    void process_backfillsRecordBeforeDispatch() {
        BlockEvidenceDTO record = waitingRecord();
        stubOnChainScan(record);
        stubSelf();
        record.setSummary(TEST_SUMMARY);
        when(evidenceSubmitApi.queryChainTxHash(BizType.GOODS_AUDIT, "CKC-20261006-1a2b3c")).thenReturn(Optional.empty());
        when(evidenceSubmitApi.submit(any(), anyString(), anyString(), anyString())).thenReturn("tx-abc");
        when(evidenceNodeDispatcher.route("goods:spu:audit:pass")).thenReturn(Optional.of(evidenceNodeHandler));
        record.setChainTxHash(null);
        record.setEvidenceState(State.WAIT);

        evidenceDomain.processOnChain();

        assertEquals("tx-abc", record.getChainTxHash());
        assertEquals(TEST_SUMMARY_HASH, record.getContentHash());
        assertEquals(State.SUCCESS, record.getEvidenceState());
    }

    @Test
    @DisplayName("processOnChain: 无 handler(已下线节点) 告警但提交不回滚, 防记录卡死")
    void process_noHandler_stillCommits() {
        BlockEvidenceDTO record = waitingRecord();
        stubOnChainScan(record);
        stubSelf();
        record.setSummary(TEST_SUMMARY);
        when(evidenceSubmitApi.queryChainTxHash(BizType.GOODS_AUDIT, "CKC-20261006-1a2b3c")).thenReturn(Optional.empty());
        when(evidenceSubmitApi.submit(any(), anyString(), anyString(), anyString())).thenReturn("tx-abc");
        when(evidenceNodeDispatcher.route("goods:spu:audit:pass")).thenReturn(Optional.empty());

        evidenceDomain.processOnChain();

        verify(evidenceRepository).update(EvidenceUpdate.success(100L, TEST_SUMMARY_HASH, "tx-abc"));
        verify(evidenceNodeHandler, never()).onChainSuccess(any());
    }

    /**
     * 桩上链提交失败 (经 processOnChain 触发内部 markFail 计数推进)
     */
    private void stubSubmitFails(BlockEvidenceDTO record, String reason) {
        record.setSummary(TEST_SUMMARY);
        stubOnChainScan(record);
        stubSelf();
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
        record.setSummary(TEST_SUMMARY);
        when(evidenceRepository.find(100L, null, null, null)).thenReturn(record);
        when(chainAccountApi.deductFee(eq(66L), eq(1), eq(100L), eq("CKC-20261006-1a2b3c-MR"), anyString())).thenReturn(DeductResult.SUCCESS);
        when(evidenceSubmitApi.queryChainTxHash(BizType.GOODS_AUDIT, "CKC-20261006-1a2b3c")).thenReturn(Optional.empty());
        when(evidenceSubmitApi.submit(any(), anyString(), anyString(), anyString())).thenReturn("tx-abc");
        stubSelf();

        evidenceDomain.manualRetry(100L);

        verify(evidenceRepository).update(EvidenceUpdate.success(100L, TEST_SUMMARY_HASH, "tx-abc"));
        verify(chainAccountApi, never()).refundFee(anyLong(), anyInt(), anyLong(), anyString(), anyString());
    }

    @Test
    @DisplayName("manualRetry: 免费(fee_cent null)零动账直接上链")
    void manualRetry_free_noDeduct() {
        BlockEvidenceDTO record = failRecord();
        record.setFeeCent(null);
        record.setSummary(TEST_SUMMARY);
        when(evidenceRepository.find(100L, null, null, null)).thenReturn(record);
        when(evidenceSubmitApi.queryChainTxHash(BizType.GOODS_AUDIT, "CKC-20261006-1a2b3c")).thenReturn(Optional.empty());
        when(evidenceSubmitApi.submit(any(), anyString(), anyString(), anyString())).thenReturn("tx-abc");
        stubSelf();

        evidenceDomain.manualRetry(100L);

        verify(chainAccountApi, never()).deductFee(anyLong(), anyInt(), anyLong(), anyString(), anyString());
        verify(evidenceRepository).update(EvidenceUpdate.success(100L, TEST_SUMMARY_HASH, "tx-abc"));
    }

    @Test
    @DisplayName("manualRetry: 扣费失败(余额不足)抛费用不足, 钱未动留 FAIL 可充值后再点")
    void manualRetry_deductFails_throwsInsufficient() {
        BlockEvidenceDTO record = failRecord();
        when(evidenceRepository.find(100L, null, null, null)).thenReturn(record);
        when(chainAccountApi.deductFee(eq(66L), eq(1), eq(100L), eq("CKC-20261006-1a2b3c-MR"), anyString())).thenReturn(DeductResult.INSUFFICIENT);

        BusinessException ex = assertThrows(BusinessException.class, () -> evidenceDomain.manualRetry(100L));

        assertTrue(ex.getMessage().contains("费用不足"));
        verify(evidenceSubmitApi, never()).submit(any(), anyString(), anyString(), anyString());
        verify(evidenceRepository, never()).update(argThat(EvidenceUpdate::isCountRetry));
        verify(chainAccountApi, never()).refundFee(anyLong(), anyInt(), anyLong(), anyString(), anyString());
    }

    @Test
    @DisplayName("manualRetry: 扣费动账结果未知记录拒绝重试(-MR 换号会绕开财务查重有双扣风险), 不触达扣费")
    void manualRetry_deductUnknownRecord_rejectedBeforeDeduct() {
        BlockEvidenceDTO record = failRecord();
        record.setFailReason(FAIL_REASON_DEDUCT_UNKNOWN);
        when(evidenceRepository.find(100L, null, null, null)).thenReturn(record);

        BusinessException ex = assertThrows(BusinessException.class, () -> evidenceDomain.manualRetry(100L));

        assertTrue(ex.getMessage().contains("对账"));
        verify(chainAccountApi, never()).deductFee(anyLong(), anyInt(), anyLong(), anyString(), anyString());
        verify(evidenceSubmitApi, never()).submit(any(), anyString(), anyString(), anyString());
    }

    @Test
    @DisplayName("manualRetry: 上链提交失败不返还不落失败原因(扣款靠事务回滚冲销) + 抛带原因业务异常")
    void manualRetry_submitFails_noRefundRollbackCoversDeduct() {
        BlockEvidenceDTO record = failRecord();
        record.setSummary(TEST_SUMMARY);
        when(evidenceRepository.find(100L, null, null, null)).thenReturn(record);
        when(chainAccountApi.deductFee(eq(66L), eq(1), eq(100L), eq("CKC-20261006-1a2b3c-MR"), anyString())).thenReturn(DeductResult.SUCCESS);
        when(evidenceSubmitApi.queryChainTxHash(BizType.GOODS_AUDIT, "CKC-20261006-1a2b3c")).thenReturn(Optional.empty());
        when(evidenceSubmitApi.submit(any(), anyString(), anyString(), anyString()))
                .thenThrow(new IllegalStateException("chain down"));
        stubSelf();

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
        when(evidenceRepository.find(100L, null, null, null)).thenReturn(record);

        assertThrows(BusinessException.class, () -> evidenceDomain.manualRetry(100L));

        verify(chainAccountApi, never()).deductFee(anyLong(), anyInt(), anyLong(), anyString(), anyString());
        verify(evidenceSubmitApi, never()).submit(any(), anyString(), anyString(), anyString());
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
    @DisplayName("数据权限 manualRetry: 非平台重试非本人记录报「存证记录不存在」, 不触达扣费")
    void manualRetry_notOwn_throwsNotFound() {
        loginAs(77L, AccountEnum.Identity.SUPPLIER);
        // failRecord accountId=66, 登录人 77 → 越权
        when(evidenceRepository.find(100L, null, null, null)).thenReturn(failRecord());

        BusinessException ex = assertThrows(BusinessException.class, () -> evidenceDomain.manualRetry(100L));

        assertEquals("存证记录不存在", ex.getMessage());
        verify(chainAccountApi, never()).deductFee(anyLong(), anyInt(), anyLong(), anyString(), anyString());
    }

    @Test
    @DisplayName("数据权限 manualRetry: 非平台重试本人记录放行, 走原重试链路")
    void manualRetry_ownRecord_proceeds() {
        loginAs(66L, AccountEnum.Identity.SUPPLIER);
        BlockEvidenceDTO record = failRecord();
        record.setSummary(TEST_SUMMARY);
        when(evidenceRepository.find(100L, null, null, null)).thenReturn(record);
        when(chainAccountApi.deductFee(eq(66L), eq(1), eq(100L), eq("CKC-20261006-1a2b3c-MR"), anyString())).thenReturn(DeductResult.SUCCESS);
        when(evidenceSubmitApi.queryChainTxHash(BizType.GOODS_AUDIT, "CKC-20261006-1a2b3c")).thenReturn(Optional.empty());
        when(evidenceSubmitApi.submit(any(), anyString(), anyString(), anyString())).thenReturn("tx-abc");
        stubSelf();

        evidenceDomain.manualRetry(100L);

        verify(evidenceRepository).update(EvidenceUpdate.success(100L, TEST_SUMMARY_HASH, "tx-abc"));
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

    @Test
    @DisplayName("interceptMessageSend: 事件键无命中不落记录, 返回 0")
    void intercept_noRecords_returnsZero() {
        when(evidenceNodeDispatcher.build("goods:spu:audit:pass", "{}")).thenReturn(List.of());

        int inserted = evidenceDomain.interceptMessageSend("goods:spu:audit:pass", "{}");

        assertEquals(0, inserted);
        verify(evidenceRepository, never()).create(any());
    }

    @Test
    @DisplayName("interceptMessageSend: 逐条幂等落库, 仅新落记录计数")
    void intercept_mixedRecords_countsOnlyNew() {
        // preEvidence 按 clientId 前缀生成存证编号, 桩 clientId 使 generate(anyString()) 命中
        when(evidenceSubmitApi.clientId()).thenReturn("ckc");
        BlockEvidenceDTO fresh = new BlockEvidenceDTO();
        fresh.setBizType(BizType.GOODS_AUDIT);
        fresh.setBizNo("88");
        fresh.setAccountType(1);
        BlockEvidenceDTO duplicate = new BlockEvidenceDTO();
        duplicate.setBizType(BizType.GOODS_AUDIT);
        duplicate.setBizNo("99");
        duplicate.setAccountType(1);
        when(evidenceNodeDispatcher.build("goods:spu:audit:pass", "{}")).thenReturn(List.of(fresh, duplicate));
        when(evidenceNoGenerator.generate(anyString())).thenReturn("CKC-20261102-000001");
        when(evidenceRepository.find(null, BizType.GOODS_AUDIT, "88", 1)).thenReturn(null);
        when(evidenceRepository.find(null, BizType.GOODS_AUDIT, "99", 1))
                .thenReturn(new BlockEvidenceDTO());

        int inserted = evidenceDomain.interceptMessageSend("goods:spu:audit:pass", "{}");

        assertEquals(1, inserted);
        verify(evidenceRepository).create(fresh);
    }
}
