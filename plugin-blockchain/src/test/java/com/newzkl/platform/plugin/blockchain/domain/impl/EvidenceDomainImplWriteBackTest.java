package com.newzkl.platform.plugin.blockchain.domain.impl;

import com.newzkl.platform.base.common.core.mq.infrastructure.utils.MQUtil;
import com.newzkl.platform.plugin.blockchain.domain.EvidenceNoGenerator;
import com.newzkl.platform.plugin.blockchain.domain.adapt.api.BlockchainConfigApi;
import com.newzkl.platform.plugin.blockchain.domain.adapt.api.ChainAccountApi;
import com.newzkl.platform.plugin.blockchain.domain.adapt.api.EvidenceSubmitApi;
import com.newzkl.platform.plugin.blockchain.domain.adapt.api.EvidenceSubmitResult;
import com.newzkl.platform.plugin.blockchain.domain.adapt.repository.CertificateRepository;
import com.newzkl.platform.plugin.blockchain.domain.adapt.repository.EvidenceRepository;
import com.newzkl.platform.plugin.blockchain.model.dto.BlockEvidenceDTO;
import com.newzkl.platform.base.common.ddd.model.enums.blockchain.BlockchainEnum.BizType;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.MockedStatic;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.support.SimpleTransactionStatus;

import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mockStatic;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

/**
 * {@code EvidenceDomainImpl} 上链成功证书编号回写测试
 *
 * <p>锁定: 证书类型存证上链成功同事务回写证书编号=存证编号 (APPLYING→OWNED CAS),
 * 回写 0 行不抛异常, 非证书类型不回写, bizNo 非数字防御</p>
 *
 * @author noah
 */
@ExtendWith(MockitoExtension.class)
@DisplayName("上链成功回写: 证书编号=存证编号, 0 行不抛, 非证书类型不回写")
class EvidenceDomainImplWriteBackTest {

    @Mock
    private EvidenceRepository evidenceRepository;

    @Mock
    private EvidenceSubmitApi evidenceSubmitApi;

    @Mock
    private EvidenceNoGenerator evidenceNoGenerator;

    @Mock
    private EvidenceNodeDispatcher evidenceNodeDispatcher;

    @Mock
    private BlockchainConfigApi blockchainConfigApi;

    @Mock
    private ChainAccountApi chainAccountApi;

    @Mock
    private CertificateRepository certificateRepository;

    @Mock
    private ObjectProvider<EvidenceDomainImpl> self;

    @Mock
    private PlatformTransactionManager transactionManager;

    @InjectMocks
    private EvidenceDomainImpl domain;

    /**
     * 构造证书签发存证记录
     *
     * @param bizType 业务类型
     * @param bizNo   业务编号
     * @return 存证记录样例
     */
    private BlockEvidenceDTO record(BizType bizType, String bizNo) {
        BlockEvidenceDTO dto = new BlockEvidenceDTO();
        dto.setId(100L);
        dto.setBizType(bizType);
        dto.setBizNo(bizNo);
        dto.setEvidenceNo("CKC-20261217-000001");
        dto.setContentHash("hash-1");
        dto.setSummary("summary");
        return dto;
    }

    /**
     * 走 onChainOne 全链路 (事务 mock 直过, 预查未命中走提交), 事务体回调真实执行
     */
    private void runOnChain(BlockEvidenceDTO record) {
        when(transactionManager.getTransaction(any())).thenReturn(new SimpleTransactionStatus());
        when(evidenceSubmitApi.queryChainTxHash(eq(record.getBizType()), eq(record.getEvidenceNo())))
                .thenReturn(Optional.empty());
        EvidenceSubmitResult submitted = new EvidenceSubmitResult();
        submitted.setChainTxHash("0xtx1");
        when(evidenceSubmitApi.submit(eq(record.getBizType()), eq(record.getEvidenceNo()),
                eq("hash-1"), any(String.class))).thenReturn(submitted);
        try (MockedStatic<MQUtil> mq = mockStatic(MQUtil.class)) {
            mq.when(() -> MQUtil.send(any(), any())).thenReturn(null);
            assertDoesNotThrow(() -> domain.onChainOne(record));
        }
    }

    @Test
    @DisplayName("证书类型存证上链成功: 回写证书编号=存证编号 (APPLYING→OWNED CAS)")
    void onChainSuccess_certificateWriteBack() {
        when(certificateRepository.writeBackCertNo(7L, "CKC-20261217-000001")).thenReturn(true);

        runOnChain(record(BizType.CERTIFICATE_ISSUE, "7"));

        verify(certificateRepository).writeBackCertNo(7L, "CKC-20261217-000001");
    }

    @Test
    @DisplayName("回写 0 行 (证书不存在或已非申请中): 不抛异常, 存证成功不受阻")
    void onChainSuccess_writeBackMiss_silent() {
        when(certificateRepository.writeBackCertNo(7L, "CKC-20261217-000001")).thenReturn(false);

        runOnChain(record(BizType.CERTIFICATE_ISSUE, "7"));

        verify(certificateRepository).writeBackCertNo(7L, "CKC-20261217-000001");
    }

    @Test
    @DisplayName("非证书类型存证: 不触发证书回写")
    void onChainSuccess_nonCertificate_noWriteBack() {
        runOnChain(record(BizType.GOODS_AUDIT, "9"));

        verifyNoInteractions(certificateRepository);
    }

    @Test
    @DisplayName("bizNo 非数字: 回写跳过不抛异常")
    void onChainSuccess_bizNoNotNumeric_skip() {
        runOnChain(record(BizType.CERTIFICATE_ISSUE, "CERT-legacy"));

        verifyNoInteractions(certificateRepository);
    }
}
