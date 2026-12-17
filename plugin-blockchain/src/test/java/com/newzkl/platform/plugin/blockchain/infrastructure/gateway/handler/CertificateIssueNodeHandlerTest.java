package com.newzkl.platform.plugin.blockchain.infrastructure.gateway.handler;

import cn.hutool.json.JSONUtil;
import cn.hutool.json.JSONObject;
import com.newzkl.platform.base.common.ddd.model.enums.blockchain.BlockchainEnum.BizType;
import com.newzkl.platform.base.common.ddd.model.enums.blockchain.BlockchainEnum.State;
import com.newzkl.platform.base.common.ddd.model.enums.finance.PurseEnum;
import com.newzkl.platform.plugin.blockchain.domain.adapt.repository.CertificateRepository;
import com.newzkl.platform.plugin.blockchain.model.dto.BlockEvidenceDTO;
import com.newzkl.platform.plugin.blockchain.model.dto.CertificateDTO;
import com.newzkl.platform.plugin.blockchain.model.enums.CertificateType;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.Mockito.when;

/**
 * {@code CertificateIssueNodeHandler} 行为测试
 *
 * <p>纯 JUnit 5 + Mockito, mock 证书仓储, 不连数据库</p>
 *
 * @author noah
 */
@ExtendWith(MockitoExtension.class)
@DisplayName("证书签发节点: 事件固定 + 归属渠道商, subject 快照读证书列, bizGroupNo=证书编号")
class CertificateIssueNodeHandlerTest {

    @Mock
    private CertificateRepository certificateRepository;

    @InjectMocks
    private CertificateIssueNodeHandler handler;

    /**
     * 构造一条已签发证书
     */
    private CertificateDTO certificateOf() {
        CertificateDTO record = new CertificateDTO();
        record.setId(501L);
        record.setCertNo("CERT-1795158");
        record.setAccountId(66L);
        record.setCertType(CertificateType.STORE_OWNERSHIP);
        record.setStoreCategory("数码");
        record.setStoreName("未来科技门店");
        record.setStoreAddress("杭州市西湖区文一西路 100 号");
        record.setContactPerson("张三");
        record.setContactPhone("13800000000");
        return record;
    }

    @Test
    @DisplayName("存证业务类型声明为 CERTIFICATE_ISSUE")
    void bizType_isCertIssue() {
        assertEquals(BizType.CERTIFICATE_ISSUE, handler.bizType());
    }

    @Test
    @DisplayName("证书命中: 一条渠道商存证, bizNo=certId, bizGroupNo=证书编号, bizTime 取负载 occurredAt")
    void build_assemblesChannelRecord() {
        when(certificateRepository.find(501L)).thenReturn(certificateOf());

        List<BlockEvidenceDTO> records = handler.build(JSONUtil.parseObj(
                "{\"certId\":501,\"occurredAt\":\"2026-12-15 10:00:00\"}"));

        assertEquals(1, records.size());
        BlockEvidenceDTO record = records.get(0);
        assertEquals(BizType.CERTIFICATE_ISSUE, record.getBizType());
        assertEquals("501", record.getBizNo());
        assertEquals(State.WAIT, record.getEvidenceState());
        assertEquals(PurseEnum.User.CHANNEL.getCode(), record.getAccountType());
        assertEquals(66L, record.getAccountId());
        assertEquals("CERT-1795158", record.getBizGroupNo());
        assertEquals("数字门店持有权证书「未来科技门店」签发, 证书编号 CERT-1795158", record.getSummary());
        assertEquals("2026-12-15 10:00:00", cn.hutool.core.date.DateUtil.format(record.getBizTime(), "yyyy-MM-dd HH:mm:ss"));

        JSONObject subject = JSONUtil.parseObj(record.getSubject());
        assertEquals(CertificateType.STORE_OWNERSHIP.getCode(), subject.getInt("certType"));
        assertEquals("数码", subject.getStr("storeCategory"));
        assertEquals("未来科技门店", subject.getStr("storeName"));
        assertEquals("杭州市西湖区文一西路 100 号", subject.getStr("storeAddress"));
        assertEquals("张三", subject.getStr("contactPerson"));
        assertEquals("13800000000", subject.getStr("contactPhone"));
        assertEquals("CERT-1795158", subject.getStr("certNo"));
    }

    @Test
    @DisplayName("证书查询为空: 不产生存证记录")
    void build_certificateMissing_returnsEmpty() {
        when(certificateRepository.find(502L)).thenReturn(null);

        assertTrue(handler.build(JSONUtil.parseObj("{\"certId\":502}")).isEmpty());
    }

    @Test
    @DisplayName("负载缺业务编号字段: 不产生存证记录且不查证书")
    void build_noBizNoField_returnsEmpty() {
        assertTrue(handler.build(JSONUtil.parseObj("{}")).isEmpty());
        org.mockito.Mockito.verifyNoInteractions(certificateRepository);
    }

    @Test
    @DisplayName("门店名称缺失: subject 不落快照 (null), 存证记录仍产生")
    void build_storeNameBlank_subjectNull() {
        CertificateDTO record = certificateOf();
        record.setStoreName(" ");
        when(certificateRepository.find(503L)).thenReturn(record);

        List<BlockEvidenceDTO> records = handler.build(JSONUtil.parseObj("{\"certId\":503}"));

        assertEquals(1, records.size());
        assertNull(records.get(0).getSubject());
    }
}
