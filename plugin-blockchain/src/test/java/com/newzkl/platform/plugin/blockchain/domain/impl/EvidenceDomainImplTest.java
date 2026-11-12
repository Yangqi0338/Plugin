package com.newzkl.platform.plugin.blockchain.domain.impl;

import com.newzkl.platform.base.common.ddd.model.enums.blockchain.BlockchainEnum;
import com.newzkl.platform.base.common.ddd.model.enums.blockchain.BlockchainEnum.BizType;
import com.newzkl.platform.base.common.ddd.model.enums.blockchain.BlockchainEnum.State;
import com.newzkl.platform.plugin.blockchain.domain.adapt.repository.EvidenceRepository;
import com.newzkl.platform.plugin.blockchain.model.dto.BlockEvidenceDTO;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyCollection;
import static org.mockito.ArgumentMatchers.anyInt;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

/**
 * {@code EvidenceDomainImpl} 存证展示记录行为测试
 *
 * <p>纯 JUnit 5 + Mockito, mock 仓储端口验证批量反查单一 IO + bizType/accountType 圈定 +
 * 同单多条取最新 + 记录直出</p>
 *
 * @author noah
 */
@ExtendWith(MockitoExtension.class)
@DisplayName("存证展示记录: 批量反查单一 IO + accountType 圈定 + 同单多条取最新 + 记录直出")
class EvidenceDomainImplTest {

    @Mock
    private EvidenceRepository evidenceRepository;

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
        when(evidenceRepository.listByBizNos(eq(BizType.GOODS_AUDIT), anyCollection(), eq(1)))
                .thenReturn(List.of());

        evidenceDomain.viewByBizNos(BizType.GOODS_AUDIT, List.of("1", "2"), 1);

        verify(evidenceRepository).listByBizNos(BizType.GOODS_AUDIT, List.of("1", "2"), 1);
    }

    @Test
    @DisplayName("viewByBizNos: 同单多条存证取 id 最大 (最新) 一条")
    void viewByBizNos_multipleRows_takesLatest() {
        when(evidenceRepository.listByBizNos(eq(BizType.GOODS_AUDIT), anyCollection(), eq(1))).thenReturn(List.of(
                record(1L, "10", State.SUCCESS, "0xold", "CKC-old"),
                record(2L, "10", State.VERIFIED, "0xnew", "CKC-new")));

        Map<String, BlockEvidenceDTO> views = evidenceDomain.viewByBizNos(BizType.GOODS_AUDIT, List.of("10"), 1);

        assertEquals("CKC-new", views.get("10").getEvidenceNo());
        assertEquals(State.VERIFIED, views.get("10").getEvidenceState());
        assertEquals("0xnew", views.get("10").getChainTxHash());
    }

    @Test
    @DisplayName("viewByBizNos: 命中记录直出仓储 DTO 同一实例, 无中间转换")
    void viewByBizNos_returnsRepositoryRecordInstance() {
        BlockEvidenceDTO dto = record(3L, "20", State.SUCCESS, "0xabc", "CKC-20");
        when(evidenceRepository.listByBizNos(eq(BizType.GOODS_AUDIT), anyCollection(), eq(1)))
                .thenReturn(List.of(dto));

        Map<String, BlockEvidenceDTO> views = evidenceDomain.viewByBizNos(BizType.GOODS_AUDIT, List.of("20"), 1);

        assertSame(dto, views.get("20"));
        assertEquals(LocalDateTime.of(2026, 11, 11, 10, 0), views.get("20").getEvidenceTime());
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
        when(evidenceRepository.listByBizNos(eq(BizType.GOODS_AUDIT), anyCollection(), eq(1)))
                .thenReturn(List.of());

        Map<String, BlockEvidenceDTO> views = evidenceDomain.viewByBizNos(BizType.GOODS_AUDIT, List.of("30"), 1);

        assertTrue(views.isEmpty());
        assertNull(views.get("30"));
    }
}
