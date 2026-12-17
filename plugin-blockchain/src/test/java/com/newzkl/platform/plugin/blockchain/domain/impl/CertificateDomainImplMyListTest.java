package com.newzkl.platform.plugin.blockchain.domain.impl;

import com.newzkl.platform.base.biz.store.application.service.StoreService;
import com.newzkl.platform.base.common.ddd.model.auth.SecurityUtils;
import com.newzkl.platform.base.common.ddd.model.enums.audit.AuditEnum.State;
import com.newzkl.platform.base.common.ddd.model.enums.blockchain.BlockchainEnum.BizType;
import com.newzkl.platform.base.common.ddd.model.enums.finance.PurseEnum;
import com.newzkl.platform.plugin.blockchain.domain.adapt.repository.CertificateRepository;
import com.newzkl.platform.plugin.blockchain.domain.adapt.repository.EvidenceRepository;
import com.newzkl.platform.plugin.blockchain.model.dto.BlockEvidenceDTO;
import com.newzkl.platform.plugin.blockchain.model.dto.CertificateDTO;
import com.newzkl.platform.plugin.blockchain.model.enums.CertificateDisplayState;
import com.newzkl.platform.plugin.blockchain.model.enums.CertificateState;
import com.newzkl.platform.plugin.blockchain.model.enums.CertificateType;
import com.newzkl.platform.plugin.blockchain.model.res.CertificateRes;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.MockedStatic;
import org.mockito.junit.jupiter.MockitoExtension;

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
 * {@link CertificateDomainImpl#myList} 我的证书列表测试
 *
 * <p>锁定: 两种证书类型各一条共两条, 展示状态后端派生 (五态: 待申请/待解锁/申请中/已持有/未通过),
 * 已持有反查存证编号, 证书编号=存证编号上链成功后回写</p>
 *
 * @author noah
 */
@ExtendWith(MockitoExtension.class)
@DisplayName("我的证书列表: displayState 五态派生 + 已持有反查存证编号")
class CertificateDomainImplMyListTest {

    @Mock
    private CertificateRepository certificateRepository;

    @Mock
    private EvidenceRepository evidenceRepository;

    @Mock
    private StoreService storeService;

    @InjectMocks
    private CertificateDomainImpl domain;

    private MockedStatic<SecurityUtils> security;

    @BeforeEach
    void setUp() {
        security = mockStatic(SecurityUtils.class);
        security.when(SecurityUtils::getAccountId).thenReturn(66L);
    }

    @AfterEach
    void tearDown() {
        security.close();
    }

    /**
     * 构造证书记录
     *
     * @param id        证书 id
     * @param certType  证书类型
     * @param certState 证书处理状态
     * @param auditState 审核状态 (存量兼容口径)
     * @return 证书样例
     */
    private CertificateDTO certificate(Long id, CertificateType certType, CertificateState certState, State auditState) {
        CertificateDTO dto = new CertificateDTO();
        dto.setId(id);
        dto.setCertType(certType);
        dto.setCertState(certState);
        dto.setAuditState(auditState);
        dto.setStoreName("未来科技门店");
        return dto;
    }

    @Test
    @DisplayName("已持有: displayState=已持有, 证书编号已回写, 反查存证编号")
    void myList_owned_backfillsEvidenceNo() {
        CertificateDTO owned = certificate(7L, CertificateType.STORE_OWNERSHIP, CertificateState.OWNED, State.SUCCESS);
        owned.setCertNo("CKC-20261216-000001");
        when(certificateRepository.findByAccount(66L, CertificateType.STORE_OWNERSHIP)).thenReturn(owned);
        when(certificateRepository.findByAccount(66L, CertificateType.DATA_RESOURCE_OWNERSHIP)).thenReturn(null);
        BlockEvidenceDTO evidence = new BlockEvidenceDTO();
        evidence.setBizType(BizType.CERTIFICATE_ISSUE);
        evidence.setBizNo("7");
        evidence.setEvidenceNo("CKC-20261216-000001");
        when(evidenceRepository.find(eq(null), eq(BizType.CERTIFICATE_ISSUE), eq("7"),
                eq(PurseEnum.User.CHANNEL.getCode()))).thenReturn(evidence);

        List<CertificateRes> list = domain.myList();

        assertEquals(2, list.size());
        assertEquals(CertificateDisplayState.OWNED, list.get(0).getDisplayState());
        assertEquals(CertificateState.OWNED, list.get(0).getCertState());
        assertEquals("CKC-20261216-000001", list.get(0).getCertNo());
        assertEquals("CKC-20261216-000001", list.get(0).getEvidenceNo());
    }

    @Test
    @DisplayName("申请中: 审核已过未上链 (上链窗口) 仍为申请中, 不反查存证编号")
    void myList_chainWindow_staysApplying() {
        CertificateDTO applying = certificate(8L, CertificateType.STORE_OWNERSHIP,
                CertificateState.APPLYING, State.SUCCESS);
        when(certificateRepository.findByAccount(66L, CertificateType.STORE_OWNERSHIP)).thenReturn(applying);
        when(certificateRepository.findByAccount(66L, CertificateType.DATA_RESOURCE_OWNERSHIP)).thenReturn(null);

        List<CertificateRes> list = domain.myList();

        assertEquals(CertificateDisplayState.APPLYING, list.get(0).getDisplayState());
        assertEquals(CertificateState.APPLYING, list.get(0).getCertState());
        assertNull(list.get(0).getCertNo());
        assertNull(list.get(0).getEvidenceNo());
        verify(evidenceRepository, never()).find(any(), any(), any(), any());
    }

    @Test
    @DisplayName("未通过: displayState=未通过")
    void myList_refused() {
        CertificateDTO refused = certificate(8L, CertificateType.STORE_OWNERSHIP,
                CertificateState.REFUSED, State.FAIL);
        when(certificateRepository.findByAccount(66L, CertificateType.STORE_OWNERSHIP)).thenReturn(refused);
        when(certificateRepository.findByAccount(66L, CertificateType.DATA_RESOURCE_OWNERSHIP)).thenReturn(null);

        List<CertificateRes> list = domain.myList();

        assertEquals(CertificateDisplayState.REFUSED, list.get(0).getDisplayState());
        assertEquals(CertificateState.REFUSED, list.get(0).getCertState());
    }

    @Test
    @DisplayName("存量兼容: cert_state 未落值按审核态归位 (SUCCESS 归申请中)")
    void myList_legacyNullCertState_resolvedByAuditState() {
        CertificateDTO legacy = certificate(7L, CertificateType.STORE_OWNERSHIP, null, State.SUCCESS);
        when(certificateRepository.findByAccount(66L, CertificateType.STORE_OWNERSHIP)).thenReturn(legacy);
        when(certificateRepository.findByAccount(66L, CertificateType.DATA_RESOURCE_OWNERSHIP)).thenReturn(null);

        List<CertificateRes> list = domain.myList();

        assertEquals(CertificateDisplayState.APPLYING, list.get(0).getDisplayState());
        assertEquals(CertificateState.APPLYING, list.get(0).getCertState());
    }

    @Test
    @DisplayName("无记录: 门店持有权待申请; 数据资源持有权前置未持有待解锁")
    void myList_noRecord_waitApplyAndWaitUnlock() {
        when(certificateRepository.findByAccount(66L, CertificateType.STORE_OWNERSHIP)).thenReturn(null);
        when(certificateRepository.findByAccount(66L, CertificateType.DATA_RESOURCE_OWNERSHIP)).thenReturn(null);

        List<CertificateRes> list = domain.myList();

        assertEquals(CertificateDisplayState.WAIT_APPLY, list.get(0).getDisplayState());
        assertNull(list.get(0).getCertState());
        assertNull(list.get(0).getCertNo());
        assertEquals(CertificateDisplayState.WAIT_UNLOCK, list.get(1).getDisplayState());
    }

    @Test
    @DisplayName("无记录: 门店持有权已持有后数据资源持有权待申请")
    void myList_noRecord_priorOwned_waitApply() {
        CertificateDTO owned = certificate(7L, CertificateType.STORE_OWNERSHIP, CertificateState.OWNED, State.SUCCESS);
        when(certificateRepository.findByAccount(66L, CertificateType.STORE_OWNERSHIP)).thenReturn(owned);
        when(certificateRepository.findByAccount(66L, CertificateType.DATA_RESOURCE_OWNERSHIP)).thenReturn(null);
        when(evidenceRepository.find(eq(null), eq(BizType.CERTIFICATE_ISSUE), eq("7"),
                eq(PurseEnum.User.CHANNEL.getCode()))).thenReturn(null);

        List<CertificateRes> list = domain.myList();

        assertEquals(CertificateDisplayState.WAIT_APPLY, list.get(1).getDisplayState());
    }
}
