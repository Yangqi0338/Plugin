package com.newzkl.platform.plugin.blockchain.infrastructure.gateway.handler;

import cn.hutool.core.util.StrUtil;
import cn.hutool.json.JSONObject;
import com.newzkl.platform.plugin.blockchain.domain.adapt.handler.EvidenceNodeHandler;
import com.newzkl.platform.plugin.blockchain.model.dto.BlockEvidenceDTO;
import com.newzkl.platform.plugin.blockchain.model.enums.EvidenceBizType;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;

import java.util.Optional;

/**
 * 证书签发上链节点 (预留)
 *
 * <p>证书中心业务尚未落地, tag {@code certificate:issued} 已在 {@code MQ.Tag} 预埋,
 * 本节点按"负载自带证书事实"约定先直读组装: 约定负载含 {@code certNo}(证书编号),
 * 摘要拼证书编号与负载其余字段; 负载契约由证书业务实现方定稿后在此定稿,
 * 定稿前业务不会投递该 tag, 节点静默不产生记录</p>
 *
 * @author noah
 */
@Slf4j
@Component
public class CertificateIssueNodeHandler implements EvidenceNodeHandler {

    /**
     * 存证业务类型
     */
    private static final EvidenceBizType BIZ_TYPE = EvidenceBizType.CERTIFICATE_ISSUE;

    /**
     * 负载中证书编号字段名 (与证书业务实现方的契约, 定稿后如有调整同步此处)
     */
    private static final String BIZ_NO_FIELD = "certNo";

    @Override
    public String event() {
        return BIZ_TYPE.getEvent();
    }

    @Override
    public Optional<BlockEvidenceDTO> build(JSONObject payload) {
        String certNo = payload.getStr(BIZ_NO_FIELD);
        if (StrUtil.isEmpty(certNo)) {
            log.warn("节点命中但负载缺业务编号字段, event : {}, bizNoField : {}", event(), BIZ_NO_FIELD);
            return Optional.empty();
        }
        BlockEvidenceDTO record = new BlockEvidenceDTO();
        record.setBizType(BIZ_TYPE);
        record.setBizNo(certNo);
        record.setSummary(StrUtil.format("证书签发，证书编号 {}", certNo));
        return Optional.of(record);
    }
}
