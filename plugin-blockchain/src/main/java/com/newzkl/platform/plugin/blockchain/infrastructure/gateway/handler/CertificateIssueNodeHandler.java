package com.newzkl.platform.plugin.blockchain.infrastructure.gateway.handler;

import cn.hutool.core.util.StrUtil;
import cn.hutool.json.JSONObject;
import com.newzkl.platform.base.common.ddd.model.enums.blockchain.BlockchainEnum.BizType;
import com.newzkl.platform.base.common.ddd.model.enums.finance.PurseEnum;
import com.newzkl.platform.plugin.blockchain.domain.adapt.repository.CertificateRepository;
import com.newzkl.platform.plugin.blockchain.model.dto.BlockEvidenceDTO;
import com.newzkl.platform.plugin.blockchain.model.dto.CertificateDTO;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

/**
 * 数字权益证书签发上链节点 (证书类型存证, cert_no 由发送侧钩子按摘要哈希落值)
 *
 * @author noah
 */
@Slf4j
@Component
public class CertificateIssueNodeHandler extends AbstractEvidenceNodeHandler {

    /**
     * 证书仓储 (查证书组装上链信息快照)
     */
    private final CertificateRepository certificateRepository;

    public CertificateIssueNodeHandler(CertificateRepository certificateRepository) {
        super(BizType.CERTIFICATE_ISSUE, "certId");
        this.certificateRepository = certificateRepository;
    }

    @Override
    protected List<BlockEvidenceDTO> assemble(String bizNo, JSONObject payload) {
        CertificateDTO record = certificateRepository.find(Long.parseLong(bizNo));
        if (record == null) {
            log.warn("证书查询为空, 不产生存证记录, event : {}, certId : {}", bizType().getEvent(), bizNo);
            return List.of();
        }
        String typeName = record.getCertType() == null ? "" : record.getCertType().getValue();
        String summary = StrUtil.format("{}证书「{}」签发, 证书编号 {}",
                typeName, record.getStoreName(), record.getCertNo());
        String subject = buildSubject(record, typeName);
        // 业务发生时间: 负载 occurredAt (签发时刻) 优先
        LocalDateTime bizTime = payload.getLocalDateTime("occurredAt", null);
        List<BlockEvidenceDTO> records = new ArrayList<>();
        for (PurseEnum.User role : bizType().getChainRoles()) {
            Long accountId = role == PurseEnum.User.CHANNEL ? record.getAccountId() : null;
            if (accountId == null) {
                log.info("角色归属缺失, 跳过该角色存证, event : {}, role : {}, certId : {}",
                        bizType().getEvent(), role, bizNo);
                continue;
            }
            BlockEvidenceDTO evidence = newRecord(role, accountId, summary);
            evidence.setBizGroupNo(record.getCertNo());
            evidence.setSubject(subject);
            evidence.setBizTime(bizTime);
            records.add(evidence);
        }
        return records;
    }

    /**
     * 构建展示主体快照 (证书上链信息, 办理提交时点已定格)
     *
     * @param record   证书
     * @param typeName 证书类型描述
     * @return 快照 JSON: certType/storeCategory/storeName/storeAddress/contactPerson/contactPhone/certNo,
     * 空字段不落; storeName 缺失返回 null
     */
    private String buildSubject(CertificateDTO record, String typeName) {
        if (StrUtil.isBlank(record.getStoreName())) {
            return null;
        }
        JSONObject subject = new JSONObject();
        subject.set("certType", record.getCertType() == null ? null : record.getCertType().getCode());
        subject.set("storeCategory", record.getStoreCategory());
        subject.set("storeName", record.getStoreName());
        subject.set("storeAddress", record.getStoreAddress());
        subject.set("contactPerson", record.getContactPerson());
        subject.set("contactPhone", record.getContactPhone());
        subject.set("certNo", record.getCertNo());
        return subject.toString();
    }
}
