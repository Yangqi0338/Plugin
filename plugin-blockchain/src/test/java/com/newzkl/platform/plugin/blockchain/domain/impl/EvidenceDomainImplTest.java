package com.newzkl.platform.plugin.blockchain.domain.impl;

import com.newzkl.platform.base.common.core.mq.infrastructure.utils.MQUtil;
import com.newzkl.platform.base.common.core.mq.model.constant.MQ;
import com.newzkl.platform.base.common.core.model.exception.BusinessException;
import com.newzkl.platform.base.common.core.redis.utils.RedisUtil;
import com.newzkl.platform.base.common.ddd.model.auth.SecurityUtils;
import com.newzkl.platform.base.common.ddd.model.enums.account.AccountEnum;
import com.newzkl.platform.base.common.ddd.model.enums.blockchain.BlockchainEnum;
import com.newzkl.platform.base.common.ddd.model.enums.blockchain.BlockchainEnum.BizType;
import com.newzkl.platform.base.common.ddd.model.enums.blockchain.BlockchainEnum.State;
import com.newzkl.platform.base.common.ddd.model.enums.blockchain.BlockchainEnum.VerifyChannel;
import com.newzkl.platform.base.common.ddd.model.enums.blockchain.BlockchainEnum.VerifyResult;
import com.newzkl.platform.base.common.ddd.model.vo.ChainVO;
import com.newzkl.platform.base.common.ddd.model.vo.ChainVOBuilder;
import com.newzkl.platform.plugin.blockchain.domain.adapt.api.EvidenceSubmitApi;
import com.newzkl.platform.plugin.blockchain.domain.adapt.repository.EvidenceRepository;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.newzkl.platform.base.common.ddd.model.enums.finance.PurseEnum;
import com.newzkl.platform.plugin.blockchain.model.dto.BlockEvidenceDTO;
import com.newzkl.platform.plugin.blockchain.model.dto.EvidenceVerifyDTO;
import com.newzkl.platform.plugin.blockchain.model.event.BlockchainVerifyEvent;
import com.newzkl.platform.plugin.blockchain.model.query.EvidenceQuery;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.MockedStatic;
import org.mockito.junit.jupiter.MockitoExtension;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyCollection;
import static org.mockito.ArgumentMatchers.anyInt;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.argThat;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mockStatic;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

/**
 * {@code EvidenceDomainImpl} 存证展示记录行为测试
 *
 * <p>纯 JUnit 5 + Mockito, mock 仓储端口验证批量反查单一 IO + bizType/accountType 圈定 +
 * 同单多条取最新 + 记录直出 + 链名称组装</p>
 *
 * @author noah
 */
@ExtendWith(MockitoExtension.class)
@DisplayName("存证展示记录: 批量反查单一 IO + accountType 圈定 + 同单多条取最新 + 记录直出")
class EvidenceDomainImplTest {

    @Mock
    private EvidenceRepository evidenceRepository;

    @Mock
    private EvidenceSubmitApi evidenceSubmitApi;

    @InjectMocks
    private EvidenceDomainImpl evidenceDomain;

    private static BlockEvidenceDTO record(Long id, String bizNo, State state, String txHash, String evidenceNo) {
        BlockEvidenceDTO dto = new BlockEvidenceDTO();
        dto.setId(id);
        dto.setBizType(BizType.GOODS_AUDIT);
        dto.setBizNo(bizNo);
        dto.setEvidenceState(state);
        dto.setChainTxHash(txHash);
        dto.setEvidenceNo(evidenceNo);
        dto.setEvidenceTime(LocalDateTime.of(2026, 11, 11, 10, 0));
        return dto;
    }

    @Test
    @DisplayName("viewByBizNos: 按业务类型/编号集合/账户口径一次性反查")
    void viewByBizNos_singleRepoCall() {
        try (MockedStatic<RedisUtil> redis = mockStatic(RedisUtil.class)) {
            when(evidenceRepository.listByBizNos(eq(BizType.GOODS_AUDIT), anyCollection(), eq(1)))
                    .thenReturn(List.of());

            evidenceDomain.viewByBizNos(BizType.GOODS_AUDIT, List.of("1", "2"), 1);

            verify(evidenceRepository).listByBizNos(BizType.GOODS_AUDIT, List.of("1", "2"), 1);
        }
    }

    @Test
    @DisplayName("viewByBizNos: 同单多条存证取 id 最大 (最新) 一条")
    void viewByBizNos_multipleRows_takesLatest() {
        try (MockedStatic<RedisUtil> redis = mockStatic(RedisUtil.class)) {
            when(evidenceRepository.listByBizNos(eq(BizType.GOODS_AUDIT), anyCollection(), eq(1))).thenReturn(List.of(
                    record(1L, "10", State.SUCCESS, "0xold", "CKC-old"),
                    record(2L, "10", State.VERIFIED, "0xnew", "CKC-new")));

            Map<String, BlockEvidenceDTO> views = evidenceDomain.viewByBizNos(BizType.GOODS_AUDIT, List.of("10"), 1);

            assertEquals("CKC-new", views.get("10").getEvidenceNo());
            assertEquals(State.VERIFIED, views.get("10").getEvidenceState());
            assertEquals("0xnew", views.get("10").getChainTxHash());
        }
    }

    @Test
    @DisplayName("viewByBizNos: 命中记录直出仓储 DTO 同一实例, 链名称原地补齐")
    void viewByBizNos_returnsRepositoryRecordInstance() {
        try (MockedStatic<RedisUtil> redis = mockStatic(RedisUtil.class)) {
            BlockEvidenceDTO dto = record(3L, "20", State.SUCCESS, "0xabc", "CKC-20");
            dto.setClientId("ckc");
            when(evidenceRepository.listByBizNos(eq(BizType.GOODS_AUDIT), anyCollection(), eq(1)))
                    .thenReturn(List.of(dto));
            when(evidenceSubmitApi.chainName(eq("ckc"))).thenReturn("中国知链CKC主网");

            Map<String, BlockEvidenceDTO> views = evidenceDomain.viewByBizNos(BizType.GOODS_AUDIT, List.of("20"), 1);

            assertSame(dto, views.get("20"));
            assertEquals(LocalDateTime.of(2026, 11, 11, 10, 0), views.get("20").getEvidenceTime());
            assertEquals("中国知链CKC主网", views.get("20").getChainName());
        }
    }

    @Test
    @DisplayName("viewByBizNos: 缓存命中 (展示字段整组) 重建 DTO 直出, 不查仓储")
    void viewByBizNos_cacheHit_noRepoCall() {
        try (MockedStatic<RedisUtil> redis = mockStatic(RedisUtil.class)) {
            ChainVO cached = ChainVOBuilder.builder().clientId("ckc").chainTxHash("0x40").evidenceNo("CKC-40")
                    .evidenceState(State.SUCCESS)
                    .evidenceTime(LocalDateTime.of(2026, 11, 11, 10, 0)).blockHeight(8426508L)
                    .chainName("中国知链CKC主网").bizTypeDesc("商品审核通过").build();
            redis.when(() -> RedisUtil.hGet(anyString(), eq("40"))).thenReturn(cached);

            Map<String, BlockEvidenceDTO> views = evidenceDomain.viewByBizNos(BizType.GOODS_AUDIT, List.of("40"), 1);

            assertEquals("ckc", views.get("40").getClientId());
            assertEquals("商品审核通过", views.get("40").getBizTypeDesc());
            assertEquals("0x40", views.get("40").getChainTxHash());
            assertEquals("CKC-40", views.get("40").getEvidenceNo());
            assertEquals(State.SUCCESS, views.get("40").getEvidenceState());
            assertEquals(LocalDateTime.of(2026, 11, 11, 10, 0), views.get("40").getEvidenceTime());
            assertEquals(8426508L, views.get("40").getBlockHeight());
            assertEquals("中国知链CKC主网", views.get("40").getChainName());
            verify(evidenceRepository, never()).listByBizNos(any(), anyCollection(), anyInt());
        }
    }

    @Test
    @DisplayName("viewByBizNos: 仓储只回已上链/已核验记录, 命中记录全部写缓存")
    void viewByBizNos_onlyOnChainCached() {
        try (MockedStatic<RedisUtil> redis = mockStatic(RedisUtil.class)) {
            when(evidenceRepository.listByBizNos(eq(BizType.GOODS_AUDIT), anyCollection(), eq(1))).thenReturn(List.of(
                    record(5L, "50", State.SUCCESS, "0x50", "CKC-50"),
                    record(6L, "60", State.VERIFIED, "0x60", "CKC-60")));

            evidenceDomain.viewByBizNos(BizType.GOODS_AUDIT, List.of("50", "60"), 1);

            redis.verify(() -> RedisUtil.hSet(anyString(), eq("50"), any()));
            redis.verify(() -> RedisUtil.hSet(anyString(), eq("60"), any()));
        }
    }

    @Test
    @DisplayName("viewByBizNos: 空编号集合零仓储交互, 返回空 Map")
    void viewByBizNos_emptyInput_noRepoCall() {
        Map<String, BlockEvidenceDTO> views = evidenceDomain.viewByBizNos(BizType.GOODS_AUDIT, List.of(), 1);

        assertTrue(views.isEmpty());
        verify(evidenceRepository, never()).listByBizNos(any(), anyCollection(), anyInt());
    }

    @Test
    @DisplayName("viewByBizNos: 仓储无命中返回空 Map, 取值安全为 null")
    void viewByBizNos_noHit_returnsEmptyMap() {
        try (MockedStatic<RedisUtil> redis = mockStatic(RedisUtil.class)) {
            when(evidenceRepository.listByBizNos(eq(BizType.GOODS_AUDIT), anyCollection(), eq(1)))
                    .thenReturn(List.of());

            Map<String, BlockEvidenceDTO> views = evidenceDomain.viewByBizNos(BizType.GOODS_AUDIT, List.of("30"), 1);

            assertTrue(views.isEmpty());
            assertNull(views.get("30"));
        }
    }

    @Test
    @DisplayName("listByGroupNo: 按聚合编号/账户口径透传仓储, 全状态直出")
    void listByGroupNo_delegatesToRepo() {
        BlockEvidenceDTO record = record(30L, "A1", State.WAIT, null, "CKC-9");
        record.setBizGroupNo("DD2026001");
        when(evidenceRepository.listAllByGroupNo("DD2026001", 1)).thenReturn(List.of(record));

        List<BlockEvidenceDTO> records = evidenceDomain.listByGroupNo("DD2026001", 1);

        assertEquals(List.of(30L), records.stream().map(BlockEvidenceDTO::getId).toList());
        assertEquals(State.WAIT, records.get(0).getEvidenceState());
    }

    @Test
    @DisplayName("listByGroupNo: 聚合编号空白零仓储交互, 返回空列表")
    void listByGroupNo_blank_noRepoCall() {
        assertTrue(evidenceDomain.listByGroupNo(" ", 1).isEmpty());

        verify(evidenceRepository, never()).listAllByGroupNo(anyString(), anyInt());
    }

    @Test
    @DisplayName("verifyByNo: 按存证编号命中已核验记录, 查询语义直出 + PASS 核验事件, 不回查链")
    void verifyByNo_evidenceNoHit_verifiedQuerySemantics() {
        try (MockedStatic<SecurityUtils> security = mockStatic(SecurityUtils.class);
             MockedStatic<MQUtil> mq = mockStatic(MQUtil.class)) {
            security.when(SecurityUtils::getIdentity).thenReturn(AccountEnum.Identity.PLATFORM);
            BlockEvidenceDTO record = record(9L, "90", State.VERIFIED, "0x90", "CKC-20261215-000009");
            record.setCertNo("hash-cert-9");
            when(evidenceRepository.findByEvidenceNo("CKC-20261215-000009")).thenReturn(record);

            EvidenceVerifyDTO result = evidenceDomain.verifyByNo("CKC-20261215-000009");

            assertEquals("CKC-20261215-000009", result.getEvidenceNo());
            assertEquals("hash-cert-9", result.getCertNo());
            verify(evidenceRepository).saveVerifyLog(record);
            verify(evidenceRepository, never()).findByCertNo(anyString());
            verify(evidenceSubmitApi, never()).queryChainTxHash(any(), anyString());
            mq.verify(() -> MQUtil.send(eq(MQ.Tag.BLOCKCHAIN_VERIFY),
                    argThat(event -> ((BlockchainVerifyEvent) event).getResult() == VerifyResult.PASS)));
        }
    }

    @Test
    @DisplayName("verifyByNo: 存证编号未命中自适应落证书编号查询")
    void verifyByNo_fallsBackToCertNo() {
        try (MockedStatic<SecurityUtils> security = mockStatic(SecurityUtils.class)) {
            security.when(SecurityUtils::getIdentity).thenReturn(AccountEnum.Identity.PLATFORM);
            when(evidenceRepository.findByEvidenceNo("hash-cert-8")).thenReturn(null);
            when(evidenceRepository.findByCertNo("hash-cert-8")).thenReturn(
                    record(8L, "80", State.WAIT, null, "CKC-20261215-000008"));

            BusinessException ex = assertThrows(BusinessException.class, () -> evidenceDomain.verifyByNo("hash-cert-8"));

            assertEquals("仅已上链记录可核验", ex.getMessage());
            verify(evidenceRepository).findByCertNo("hash-cert-8");
        }
    }

    @Test
    @DisplayName("verifyByNo: 双编号均未命中, 非平台按不存在拒绝 (防探测同文案)")
    void verifyByNo_notFound_antiProbe() {
        try (MockedStatic<SecurityUtils> security = mockStatic(SecurityUtils.class)) {
            security.when(SecurityUtils::getIdentity).thenReturn(AccountEnum.Identity.SUPPLIER);
            security.when(SecurityUtils::getAccountId).thenReturn(1L);
            when(evidenceRepository.findByEvidenceNo("CKC-X")).thenReturn(null);
            when(evidenceRepository.findByCertNo("CKC-X")).thenReturn(null);

            BusinessException ex = assertThrows(BusinessException.class, () -> evidenceDomain.verifyByNo("CKC-X"));

            assertEquals("存证记录不存在", ex.getMessage());
        }
    }

    @Test
    @DisplayName("verifyByNo: 非平台核验他人记录被拒")
    void verifyByNo_otherOwnerRejected() {
        try (MockedStatic<SecurityUtils> security = mockStatic(SecurityUtils.class)) {
            security.when(SecurityUtils::getIdentity).thenReturn(AccountEnum.Identity.CHANNEL);
            security.when(SecurityUtils::getAccountId).thenReturn(66L);
            BlockEvidenceDTO record = record(7L, "70", State.SUCCESS, "0x70", "CKC-20261215-000007");
            record.setAccountId(77L);
            record.setCertNo("hash-cert-7");
            when(evidenceRepository.findByEvidenceNo("CKC-20261215-000007")).thenReturn(null);
            when(evidenceRepository.findByCertNo("CKC-20261215-000007")).thenReturn(record);

            BusinessException ex = assertThrows(BusinessException.class, () -> evidenceDomain.verifyByNo("CKC-20261215-000007"));

            assertEquals("存证记录不存在", ex.getMessage());
        }
    }

    @Test
    @DisplayName("verifyByNo: 链上未查到记 FAIL 核验事件, 渠道商身份落渠道商核验渠道")
    void verifyByNo_chainMiss_publishesFailEventWithChannel() {
        try (MockedStatic<SecurityUtils> security = mockStatic(SecurityUtils.class);
             MockedStatic<MQUtil> mq = mockStatic(MQUtil.class)) {
            security.when(SecurityUtils::getIdentity).thenReturn(AccountEnum.Identity.CHANNEL);
            security.when(SecurityUtils::getAccountId).thenReturn(66L);
            BlockEvidenceDTO record = record(6L, "60", State.SUCCESS, "0x60", "CKC-20261215-000006");
            record.setAccountId(66L);
            when(evidenceRepository.findByEvidenceNo("CKC-20261215-000006")).thenReturn(record);
            when(evidenceSubmitApi.queryChainTxHash(BizType.GOODS_AUDIT, "CKC-20261215-000006"))
                    .thenReturn(Optional.empty());

            BusinessException ex = assertThrows(BusinessException.class, () -> evidenceDomain.verifyByNo("CKC-20261215-000006"));

            assertEquals("核验失败: 链上未查到该存证", ex.getMessage());
            mq.verify(() -> MQUtil.send(eq(MQ.Tag.BLOCKCHAIN_VERIFY),
                    argThat(event -> {
                        BlockchainVerifyEvent verifyEvent = (BlockchainVerifyEvent) event;
                        return verifyEvent.getResult() == VerifyResult.FAIL
                                && verifyEvent.getChannel() == VerifyChannel.CHANNEL;
                    })));
        }
    }

    @Test
    @DisplayName("verifyByNo: 编号空白直接拒绝, 零仓储交互")
    void verifyByNo_blank_rejected() {
        BusinessException ex = assertThrows(BusinessException.class, () -> evidenceDomain.verifyByNo(" "));

        assertEquals("编号不能为空", ex.getMessage());
        verifyNoInteractions(evidenceRepository);
    }

}

