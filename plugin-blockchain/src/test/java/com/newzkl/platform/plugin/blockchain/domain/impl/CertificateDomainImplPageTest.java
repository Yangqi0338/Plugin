package com.newzkl.platform.plugin.blockchain.domain.impl;

import com.baomidou.mybatisplus.core.metadata.IPage;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.newzkl.platform.base.biz.store.application.service.StoreService;
import com.newzkl.platform.base.common.ddd.model.auth.SecurityUtils;
import com.newzkl.platform.base.common.ddd.model.enums.account.AccountEnum;
import com.newzkl.platform.base.common.ddd.model.enums.audit.AuditEnum.State;
import com.newzkl.platform.base.common.ddd.model.enums.blockchain.BlockchainEnum;
import com.newzkl.platform.base.common.ddd.model.enums.blockchain.BlockchainEnum.BizType;
import com.newzkl.platform.base.common.ddd.model.enums.finance.PurseEnum;
import com.newzkl.platform.plugin.blockchain.domain.adapt.repository.CertificateRepository;
import com.newzkl.platform.plugin.blockchain.domain.adapt.repository.EvidenceRepository;
import com.newzkl.platform.plugin.blockchain.model.dto.BlockEvidenceDTO;
import com.newzkl.platform.plugin.blockchain.model.dto.CertificateDTO;
import com.newzkl.platform.plugin.blockchain.model.enums.CertificateType;
import com.newzkl.platform.plugin.blockchain.model.query.CertificateQuery;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.MockedStatic;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.Collection;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mockStatic;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

/**
 * {@link CertificateDomainImpl#page} 证书分页存证回填测试
 *
 * <p>锁定: 存证字段以证书签发存证记录为单一来源, 审核通过才反查, 全状态反查 (中间态可见),
 * 未命中存证的证书回填字段保持 null</p>
 *
 * @author noah
 */
@ExtendWith(MockitoExtension.class)
@DisplayName("证书分页: 审核通过批量反查存证全状态回填")
class CertificateDomainImplPageTest {

    @Mock
    private CertificateRepository certificateRepository;

    @Mock
    private EvidenceRepository evidenceRepository;

    @Mock
    private StoreService storeService;

    @InjectMocks
    private CertificateDomainImpl domain;

    /**
     * 构造证书
     *
     * @param id         证书 id
     * @param auditState 审核状态
     * @return 证书样例
     */
    private CertificateDTO certificate(Long id, State auditState) {
        CertificateDTO dto = new CertificateDTO();
        dto.setId(id);
        dto.setCertType(CertificateType.STORE_OWNERSHIP);
        dto.setAuditState(auditState);
        return dto;
    }

    /**
     * 构造证书签发存证记录
     *
     * @param bizNo 业务编号 (证书 id)
     * @return 存证记录样例
     */
    private BlockEvidenceDTO evidence(String bizNo) {
        BlockEvidenceDTO dto = new BlockEvidenceDTO();
        dto.setBizType(BizType.CERTIFICATE_ISSUE);
        dto.setBizNo(bizNo);
        dto.setEvidenceState(BlockchainEnum.State.SUCCESS);
        dto.setEvidenceNo("CKC-20261216-000001");
        dto.setCertNo("hash-cert-1");
        dto.setChainTxHash("0xtx1");
        return dto;
    }

    @Test
    @DisplayName("审核通过的证书回填存证四字段, 审核中不反查不回填")
    void page_backfillsIssuedOnly() {
        try (MockedStatic<SecurityUtils> security = mockStatic(SecurityUtils.class)) {
            security.when(SecurityUtils::getIdentity).thenReturn(AccountEnum.Identity.PLATFORM);
            CertificateDTO issued = certificate(7L, State.SUCCESS);
            CertificateDTO auditing = certificate(8L, State.AUDITING);
            Page<CertificateDTO> source = new Page<>(1, 10);
            source.setRecords(List.of(issued, auditing));
            when(certificateRepository.pageByQuery(any(CertificateQuery.class))).thenReturn(source);
            when(evidenceRepository.listAllByBizNos(eq(BizType.CERTIFICATE_ISSUE),
                    eq(List.of("7")), eq(PurseEnum.User.CHANNEL.getCode())))
                    .thenReturn(List.of(evidence("7")));

            IPage<CertificateDTO> page = domain.page(new CertificateQuery());

            assertEquals(BlockchainEnum.State.SUCCESS, page.getRecords().get(0).getEvidenceState());
            assertEquals("CKC-20261216-000001", page.getRecords().get(0).getEvidenceNo());
            assertEquals("hash-cert-1", page.getRecords().get(0).getChainCertNo());
            assertEquals("0xtx1", page.getRecords().get(0).getChainTxHash());
            assertNull(page.getRecords().get(1).getEvidenceState());
            assertNull(page.getRecords().get(1).getEvidenceNo());
        }
    }

    @Test
    @DisplayName("整页无审核通过的证书不触发存证反查 IO")
    void page_noIssued_skipsEvidenceLookup() {
        try (MockedStatic<SecurityUtils> security = mockStatic(SecurityUtils.class)) {
            security.when(SecurityUtils::getIdentity).thenReturn(AccountEnum.Identity.PLATFORM);
            Page<CertificateDTO> source = new Page<>(1, 10);
            source.setRecords(List.of(certificate(8L, State.AUDITING), certificate(9L, State.FAIL)));
            when(certificateRepository.pageByQuery(any(CertificateQuery.class))).thenReturn(source);

            domain.page(new CertificateQuery());

            verify(evidenceRepository, never()).listAllByBizNos(any(), any(Collection.class), any());
        }
    }

    @Test
    @DisplayName("审核通过但存证记录未落 (签发事件窗口), 回填字段保持 null 不报错")
    void page_issuedEvidenceMissing_keepsNull() {
        try (MockedStatic<SecurityUtils> security = mockStatic(SecurityUtils.class)) {
            security.when(SecurityUtils::getIdentity).thenReturn(AccountEnum.Identity.PLATFORM);
            Page<CertificateDTO> source = new Page<>(1, 10);
            source.setRecords(List.of(certificate(7L, State.SUCCESS)));
            when(certificateRepository.pageByQuery(any(CertificateQuery.class))).thenReturn(source);
            when(evidenceRepository.listAllByBizNos(eq(BizType.CERTIFICATE_ISSUE),
                    eq(List.of("7")), eq(PurseEnum.User.CHANNEL.getCode()))).thenReturn(List.of());

            IPage<CertificateDTO> page = domain.page(new CertificateQuery());

            assertNull(page.getRecords().get(0).getEvidenceState());
            assertNull(page.getRecords().get(0).getEvidenceNo());
            assertNull(page.getRecords().get(0).getChainCertNo());
            assertNull(page.getRecords().get(0).getChainTxHash());
        }
    }
}
