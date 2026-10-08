package com.newzkl.platform.plugin.blockchain.infrastructure.gateway.handler;

import cn.hutool.json.JSONObject;
import com.newzkl.platform.plugin.blockchain.model.dto.BlockEvidenceDTO;
import com.newzkl.platform.plugin.blockchain.model.enums.EvidenceBizType;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * {@code CertificateIssueNodeHandler} 行为测试
 *
 * <p>预留节点: 证书业务未落地, 验证 tag 对齐与"负载含 certNo 即组装"的预埋契约</p>
 *
 * @author noah
 */
@DisplayName("证书签发节点(预留): 负载含 certNo 即组装, 缺失不产生记录")
class CertificateIssueNodeHandlerTest {

    private final CertificateIssueNodeHandler handler = new CertificateIssueNodeHandler();

    @Test
    @DisplayName("事件键: 与 MQ.Tag.CERTIFICATE_ISSUED 字面量一致")
    void event_matchesTag() {
        assertEquals("certificate:issued", handler.event());
    }

    @Test
    @DisplayName("负载含 certNo: bizNo=certNo, 摘要含证书编号")
    void build_withCertNo_assemblesRecord() {
        JSONObject payload = new JSONObject().set("certNo", "CKC-CERT-MD-260805-0042");

        Optional<BlockEvidenceDTO> record = handler.build(payload);

        assertTrue(record.isPresent());
        assertEquals(EvidenceBizType.CERTIFICATE_ISSUE, record.get().getBizType());
        assertEquals("CKC-CERT-MD-260805-0042", record.get().getBizNo());
        assertTrue(record.get().getSummary().contains("CKC-CERT-MD-260805-0042"));
    }

    @Test
    @DisplayName("缺 certNo: 返回 empty 不产生脏记录")
    void build_missingCertNo_returnsEmpty() {
        JSONObject payload = new JSONObject().set("templateType", "MD");

        assertTrue(handler.build(payload).isEmpty());
    }
}
