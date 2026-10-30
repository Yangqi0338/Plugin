package com.newzkl.platform.plugin.bi.domain.service.impl;

import cn.hutool.core.util.StrUtil;
import com.newzkl.platform.base.common.ddd.model.enums.account.AccountEnum;
import com.newzkl.platform.plugin.bi.domain.service.BiEventWriteDomain;
import com.newzkl.platform.plugin.bi.domain.service.BlockchainEventDomain;
import com.newzkl.platform.plugin.bi.infrastructure.entity.admin.BlockchainOverviewDO;
import com.newzkl.platform.plugin.bi.infrastructure.entity.admin.EvidenceTypeDO;
import com.newzkl.platform.plugin.bi.infrastructure.entity.admin.EvidenceVerifyDO;
import com.newzkl.platform.plugin.bi.infrastructure.entity.supplier.SupplierEvidenceOverviewDO;
import com.newzkl.platform.plugin.bi.infrastructure.entity.supplier.SupplierEvidenceTypeDO;
import com.newzkl.platform.plugin.bi.model.enums.BiEventType;
import com.newzkl.platform.base.common.ddd.model.enums.blockchain.BlockchainEnum.BizType;
import com.newzkl.platform.base.common.ddd.model.enums.blockchain.BlockchainEnum.VerifyChannel;
import com.newzkl.platform.base.common.ddd.model.enums.blockchain.BlockchainEnum.VerifyResult;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import java.time.LocalDateTime;

/**
 * 存证链事件写入领域服务实现
 *
 * <p>事实级双写: 一次调用同时写平台端与供应商端; 供应商账号缺失视为上游契约缺陷, 整次跳过。
 * 同一事件的所有行复用同一 eventId 与 occurredAt。</p>
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class BlockchainEventDomainImpl implements BlockchainEventDomain {

    private final BiEventWriteDomain eventWriteDomain;

    @Override
    public void onEvidenceOnChain(Long supplierId, Long evidenceId, BizType bizType,
                                  LocalDateTime occurredAt, String eventId) {
        if (!validateCommon(supplierId, eventId, "存证", evidenceId)) {
            return;
        }
        if (bizType == null) {
            log.warn("[BI][blockchain] 存证写入跳过: 存证类型非法或为空, evidenceId={}", evidenceId);
            return;
        }
        LocalDateTime effectiveOccurredAt = effectiveOccurredAt(occurredAt, eventId);

        BlockchainOverviewDO adminOverview = new BlockchainOverviewDO();
        adminOverview.setEvidenceCount(1);
        eventWriteDomain.write(adminOverview, AccountEnum.Client.ADMIN, null, evidenceId,
                BiEventType.EVIDENCE_ON_CHAIN, effectiveOccurredAt, eventId);

        EvidenceTypeDO adminType = new EvidenceTypeDO();
        adminType.setBizType(bizType.getCode());
        adminType.setEvidenceCount(1);
        eventWriteDomain.write(adminType, AccountEnum.Client.ADMIN, null, evidenceId,
                BiEventType.EVIDENCE_ON_CHAIN, effectiveOccurredAt, eventId);

        SupplierEvidenceOverviewDO supplierOverview = new SupplierEvidenceOverviewDO();
        supplierOverview.setEvidenceCount(1);
        eventWriteDomain.write(supplierOverview, AccountEnum.Client.SUPPLIER, supplierId, evidenceId,
                BiEventType.EVIDENCE_ON_CHAIN, effectiveOccurredAt, eventId);

        SupplierEvidenceTypeDO supplierType = new SupplierEvidenceTypeDO();
        supplierType.setBizType(bizType.getCode());
        supplierType.setEvidenceCount(1);
        eventWriteDomain.write(supplierType, AccountEnum.Client.SUPPLIER, supplierId, evidenceId,
                BiEventType.EVIDENCE_ON_CHAIN, effectiveOccurredAt, eventId);
    }

    @Override
    public void onCertificateIssued(Long supplierId, Long certId,
                                    LocalDateTime occurredAt, String eventId) {
        if (!validateCommon(supplierId, eventId, "证书", certId)) {
            return;
        }
        LocalDateTime effectiveOccurredAt = effectiveOccurredAt(occurredAt, eventId);

        BlockchainOverviewDO adminOverview = new BlockchainOverviewDO();
        adminOverview.setCertIssueCount(1);
        eventWriteDomain.write(adminOverview, AccountEnum.Client.ADMIN, null, certId,
                BiEventType.EVIDENCE_CERT_ISSUE, effectiveOccurredAt, eventId);

        SupplierEvidenceOverviewDO supplierOverview = new SupplierEvidenceOverviewDO();
        supplierOverview.setCertIssueCount(1);
        eventWriteDomain.write(supplierOverview, AccountEnum.Client.SUPPLIER, supplierId, certId,
                BiEventType.EVIDENCE_CERT_ISSUE, effectiveOccurredAt, eventId);
    }

    @Override
    public void onVerifyQueried(Long supplierId, Long evidenceId, VerifyChannel channel,
                                VerifyResult result, LocalDateTime occurredAt, String eventId) {
        if (!validateCommon(supplierId, eventId, "核验", evidenceId)) {
            return;
        }
        if (result == null) {
            log.warn("[BI][blockchain] 核验写入跳过: 核验结果非法或为空, evidenceId={}", evidenceId);
            return;
        }
        if (channel == null) {
            log.warn("[BI][blockchain] 核验写入跳过: 核验渠道非法或为空, evidenceId={}", evidenceId);
            return;
        }
        LocalDateTime effectiveOccurredAt = effectiveOccurredAt(occurredAt, eventId);
        BiEventType eventType = result == VerifyResult.PASS
                ? BiEventType.EVIDENCE_VERIFY
                : BiEventType.EVIDENCE_VERIFY_FAILED;

        BlockchainOverviewDO adminOverview = new BlockchainOverviewDO();
        adminOverview.setVerifyCount(1);
        eventWriteDomain.write(adminOverview, AccountEnum.Client.ADMIN, null, evidenceId,
                eventType, effectiveOccurredAt, eventId);

        EvidenceVerifyDO verify = new EvidenceVerifyDO();
        verify.setVerifyChannel(channel.getCode());
        verify.setVerifyResult(result.getCode());
        verify.setVerifyCount(1);
        eventWriteDomain.write(verify, AccountEnum.Client.ADMIN, null, evidenceId,
                eventType, effectiveOccurredAt, eventId);

        SupplierEvidenceOverviewDO supplierOverview = new SupplierEvidenceOverviewDO();
        supplierOverview.setVerifyCount(1);
        eventWriteDomain.write(supplierOverview, AccountEnum.Client.SUPPLIER, supplierId, evidenceId,
                eventType, effectiveOccurredAt, eventId);
    }

    /**
     * 公共校验: 供应商账号与幂等键为必填事实归属
     *
     * @return true 表示校验通过
     */
    private boolean validateCommon(Long supplierId, String eventId, String scene, Long factId) {
        if (supplierId == null) {
            log.warn("[BI][blockchain] {}写入跳过: 供应商账号为空, factId={}", scene, factId);
            return false;
        }
        if (StrUtil.isBlank(eventId)) {
            log.warn("[BI][blockchain] {}写入跳过: eventId 为空, factId={}", scene, factId);
            return false;
        }
        return true;
    }

    /**
     * 业务时间为空时在入口统一退化一次, 保证同一事件的多行使用同一时间
     */
    private LocalDateTime effectiveOccurredAt(LocalDateTime occurredAt, String eventId) {
        if (occurredAt != null) {
            return occurredAt;
        }
        log.warn("[BI][blockchain] 业务时间为空, 统一退化为当前时间, eventId={}", eventId);
        return LocalDateTime.now();
    }
}
