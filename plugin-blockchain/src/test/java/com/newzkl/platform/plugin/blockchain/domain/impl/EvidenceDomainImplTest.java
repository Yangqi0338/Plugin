package com.newzkl.platform.plugin.blockchain.domain.impl;

import cn.hutool.crypto.SecureUtil;
import com.newzkl.platform.plugin.blockchain.domain.EvidenceRepository;
import com.newzkl.platform.plugin.blockchain.domain.adapt.api.EvidenceSubmitApi;
import com.newzkl.platform.plugin.blockchain.domain.adapt.handler.EvidenceNodeHandler;
import com.newzkl.platform.plugin.blockchain.model.dto.BlockEvidenceDTO;
import com.newzkl.platform.plugin.blockchain.model.enums.EvidenceBizType;
import com.newzkl.platform.plugin.blockchain.model.enums.EvidenceStateEnum;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.dao.DuplicateKeyException;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

/**
 * {@code EvidenceDomainImpl} 行为测试
 *
 * <p>纯 JUnit 5 + Mockito, 不启动 Spring 容器, 不连数据库</p>
 *
 * @author noah
 */
@ExtendWith(MockitoExtension.class)
@DisplayName("存证领域: 幂等落库 + 回填式存证 + 失败重试")
class EvidenceDomainImplTest {

    @Mock
    private EvidenceRepository evidenceRepository;

    @Mock
    private EvidenceSubmitApi evidenceSubmitApi;

    @Mock
    private EvidenceNodeDispatcher evidenceNodeDispatcher;

    @InjectMocks
    private EvidenceDomainImpl evidenceDomain;

    /**
     * 构造一条待上链记录
     */
    private BlockEvidenceDTO waitingRecord() {
        BlockEvidenceDTO record = new BlockEvidenceDTO();
        record.setId(100L);
        record.setBizType(EvidenceBizType.GOODS_AUDIT.getCode());
        record.setBizNo("9527");
        record.setContent("{\"spuId\":9527}");
        record.setEvidenceState("WAIT");
        record.setRetryCount(0);
        return record;
    }

    @Test
    @DisplayName("preEvidence: 首次落库返回 true, 存证编号落库即生成")
    void preEvidence_firstInsert_returnsTrue() {
        BlockEvidenceDTO record = waitingRecord();
        when(evidenceRepository.findByBizTypeAndBizNo(EvidenceBizType.GOODS_AUDIT.getCode(), "9527"))
                .thenReturn(null);
        when(evidenceRepository.create(any(BlockEvidenceDTO.class))).thenReturn(1L);

        boolean inserted = evidenceDomain.preEvidence(record);

        assertTrue(inserted);
        assertEquals("WAIT", record.getEvidenceState());
        String evidenceNo = record.getEvidenceNo();
        assertNotNull(evidenceNo);
        assertTrue(evidenceNo.matches("CKC-\\d{8}-[0-9a-z]{1,13}"), "编号格式应为 CKC-{yyyyMMdd}-{雪花ID36进制} : " + evidenceNo);
        verify(evidenceRepository).create(record);
    }

    @Test
    @DisplayName("preEvidence: (bizType,bizNo) 已存在返回 false 且不重复插入")
    void preEvidence_alreadyExists_returnsFalseAndSkips() {
        BlockEvidenceDTO record = waitingRecord();
        when(evidenceRepository.findByBizTypeAndBizNo(EvidenceBizType.GOODS_AUDIT.getCode(), "9527"))
                .thenReturn(new BlockEvidenceDTO());

        boolean inserted = evidenceDomain.preEvidence(record);

        assertFalse(inserted);
        verify(evidenceRepository, never()).create(any());
    }

    @Test
    @DisplayName("preEvidence: 并发唯一键冲突视为已存在, 返回 false 不阻断")
    void preEvidence_duplicateKey_race_returnsFalse() {
        BlockEvidenceDTO record = waitingRecord();
        when(evidenceRepository.findByBizTypeAndBizNo(EvidenceBizType.GOODS_AUDIT.getCode(), "9527"))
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
        when(evidenceRepository.findByBizTypeAndBizNo(EvidenceBizType.GOODS_AUDIT.getCode(), "9527"))
                .thenReturn(null);
        when(evidenceRepository.create(any(BlockEvidenceDTO.class)))
                .thenThrow(new IllegalStateException("db down"));

        assertThrows(IllegalStateException.class, () -> evidenceDomain.preEvidence(record));
    }

    @Test
    @DisplayName("submitEvidence: 对快照算 hash 提交(带 bizNo+meta), 原行回填 SUCCESS")
    void submitEvidence_submitsHashAndFillsResult() {
        BlockEvidenceDTO record = waitingRecord();
        String contentHash = SecureUtil.sha256(record.getContent());
        when(evidenceSubmitApi.submit(eq("9527"), eq(contentHash), anyString())).thenReturn("tx-abc");

        evidenceDomain.submitEvidence(record);

        ArgumentCaptor<String> metaCaptor = ArgumentCaptor.forClass(String.class);
        verify(evidenceSubmitApi).submit(eq("9527"), eq(contentHash), metaCaptor.capture());
        assertTrue(metaCaptor.getValue().contains("\"bizType\":1"));
        assertTrue(metaCaptor.getValue().contains("\"bizNode\":\"GOODS_AUDIT\""));
        assertTrue(metaCaptor.getValue().contains("\"event\":\"goods:spu:audit:pass\""));

        // 存证编号落库时已生成, 回填仅摘要 + 链上交易 hash
        verify(evidenceRepository).updateResult(eq(100L), eq(contentHash), eq("tx-abc"));
    }

    @Test
    @DisplayName("markFail: 未达重试上限保持 WAIT")
    void markFail_belowThreshold_staysWaiting() {
        evidenceDomain.markFail(100L, "boom", 5);

        verify(evidenceRepository).updateRetry(eq(100L), eq("boom"), eq("WAIT"));
    }

    @Test
    @DisplayName("markFail: 达到重试上限置 FAIL 终态")
    void markFail_reachesThreshold_marksFail() {
        BlockEvidenceDTO record = waitingRecord();
        record.setRetryCount(4);
        when(evidenceRepository.findById(100L)).thenReturn(record);

        evidenceDomain.markFail(100L, "boom", 5);

        verify(evidenceRepository).updateRetry(eq(100L), eq("boom"), eq("FAIL"));
    }

    @Test
    @DisplayName("postProcess: 按 bizType 反查事件路由 handler 调 onSuccess, 成功置 DONE")
    void postProcess_success_callsHandlerAndMarksDone() {
        BlockEvidenceDTO record = waitingRecord();
        EvidenceNodeHandler handler = org.mockito.Mockito.mock(EvidenceNodeHandler.class);
        when(evidenceNodeDispatcher.route("goods:spu:audit:pass"))
                .thenReturn(java.util.Optional.of(handler));

        evidenceDomain.postProcess(record);

        verify(handler).onSuccess(record);
        verify(evidenceRepository).updateState(eq(100L), eq(EvidenceStateEnum.DONE.getCode()));
    }

    @Test
    @DisplayName("postProcess: 无 handler(已下线节点) 告警仍置 DONE, 防记录卡死")
    void postProcess_noHandler_stillMarksDone() {
        BlockEvidenceDTO record = waitingRecord();
        when(evidenceNodeDispatcher.route("goods:spu:audit:pass"))
                .thenReturn(java.util.Optional.empty());

        evidenceDomain.postProcess(record);

        verify(evidenceRepository).updateState(eq(100L), eq(EvidenceStateEnum.DONE.getCode()));
    }

    @Test
    @DisplayName("markPostFail: 未达重试上限保持 SUCCESS 待下轮")
    void markPostFail_belowThreshold_staysSuccess() {
        BlockEvidenceDTO record = waitingRecord();
        record.setRetryCount(3);
        when(evidenceRepository.findById(100L)).thenReturn(record);

        evidenceDomain.markPostFail(100L, "boom", 5);

        verify(evidenceRepository).updateRetry(eq(100L), eq("boom"), eq("SUCCESS"));
    }

    @Test
    @DisplayName("markPostFail: 达到重试上限置 POST_FAIL 终态")
    void markPostFail_reachesThreshold_marksPostFail() {
        BlockEvidenceDTO record = waitingRecord();
        record.setRetryCount(4);
        when(evidenceRepository.findById(100L)).thenReturn(record);

        evidenceDomain.markPostFail(100L, "boom", 5);

        verify(evidenceRepository).updateRetry(eq(100L), eq("boom"), eq("POST_FAIL"));
    }
}
