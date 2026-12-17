package com.newzkl.platform.plugin.bi.domain.service.impl;

import cn.hutool.core.util.StrUtil;
import com.baomidou.mybatisplus.core.toolkit.IdWorker;
import com.newzkl.platform.base.common.ddd.model.enums.account.AccountEnum;
import com.newzkl.platform.base.common.ddd.model.enums.finance.PurseEnum;
import com.newzkl.platform.plugin.bi.domain.service.BiEventWriteDomain;
import com.newzkl.platform.plugin.bi.domain.service.BlockchainEventDomain;
import com.newzkl.platform.plugin.bi.infrastructure.dao.dataset.ChannelDatasetRecordDAO;
import com.newzkl.platform.plugin.bi.infrastructure.entity.admin.BlockchainOverviewDO;
import com.newzkl.platform.plugin.bi.infrastructure.entity.admin.EvidenceTypeDO;
import com.newzkl.platform.plugin.bi.infrastructure.entity.admin.EvidenceVerifyDO;
import com.newzkl.platform.plugin.bi.infrastructure.entity.admin.OverviewDO;
import com.newzkl.platform.plugin.bi.infrastructure.entity.admin.TradeDO;
import com.newzkl.platform.plugin.bi.infrastructure.entity.channel.ChannelDatasetDO;
import com.newzkl.platform.plugin.bi.infrastructure.entity.dataset.ChannelDatasetRecordDO;
import com.newzkl.platform.plugin.bi.infrastructure.entity.supplier.SupplierEvidenceOverviewDO;
import com.newzkl.platform.plugin.bi.infrastructure.entity.supplier.SupplierEvidenceTypeDO;
import com.newzkl.platform.plugin.bi.model.enums.BiEventType;
import com.newzkl.platform.plugin.bi.model.enums.DatasetTypeEnum;
import com.newzkl.platform.base.common.ddd.model.enums.blockchain.BlockchainEnum.BizType;
import com.newzkl.platform.base.common.ddd.model.enums.blockchain.BlockchainEnum.VerifyChannel;
import com.newzkl.platform.base.common.ddd.model.enums.blockchain.BlockchainEnum.VerifyResult;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import java.time.LocalDateTime;
import java.util.List;

/**
 * 存证链事件写入领域服务实现
 *
 * <p>事实级写入: 平台端每条必写(存证看板 + 首页概况/趋势), 端侧按归属角色路由 (供应商写供应商宽表, 其余角色宽表未建前跳过);
 * 归属账号缺失视为上游契约缺陷, 整次跳过。同一事件的所有行复用同一 eventId 与 occurredAt。</p>
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class BlockchainEventDomainImpl implements BlockchainEventDomain {

    private final BiEventWriteDomain eventWriteDomain;
    private final ChannelDatasetRecordDAO datasetRecordDAO;

    @Override
    public void onEvidenceOnChain(Integer accountType, Long accountId, Long evidenceId,
                                  BizType bizType, LocalDateTime occurredAt, String eventId,
                                  Long storeId, String bizNo, String subject) {
        if (!validateCommon(accountId, eventId, "存证", evidenceId)) {
            return;
        }
        if (bizType == null) {
            log.warn("[BI][blockchain] 存证写入跳过: 存证类型非法或为空, evidenceId={}", evidenceId);
            return;
        }
        PurseEnum.User role = PurseEnum.User.getByCode(accountType);
        if (role == null) {
            log.warn("[BI][blockchain] 存证写入跳过: 归属角色非法, accountType={}, evidenceId={}", accountType, evidenceId);
            return;
        }
        LocalDateTime effectiveOccurredAt = effectiveOccurredAt(occurredAt, eventId);

        // 平台端: 存证记录数与类型分布, 角色无关每条必写
        BlockchainOverviewDO adminOverview = new BlockchainOverviewDO();
        adminOverview.setEvidenceCount(1);
        eventWriteDomain.write(adminOverview, AccountEnum.Client.ADMIN, null, evidenceId,
                BiEventType.EVIDENCE_ON_CHAIN, effectiveOccurredAt, eventId);

        EvidenceTypeDO adminType = new EvidenceTypeDO();
        adminType.setBizType(bizType.getCode());
        adminType.setEvidenceCount(1);
        eventWriteDomain.write(adminType, AccountEnum.Client.ADMIN, null, evidenceId,
                BiEventType.EVIDENCE_ON_CHAIN, effectiveOccurredAt, eventId);

        // 平台首页: 实时概况存证数(今日/昨日对比) + 近7日趋势上链量
        OverviewDO adminHomeOverview = new OverviewDO();
        adminHomeOverview.setEvidenceCount(1);
        eventWriteDomain.write(adminHomeOverview, AccountEnum.Client.ADMIN, null, evidenceId,
                BiEventType.EVIDENCE_ON_CHAIN, effectiveOccurredAt, eventId);

        TradeDO adminHomeTrade = new TradeDO();
        adminHomeTrade.setOnChainCount(1);
        eventWriteDomain.write(adminHomeTrade, AccountEnum.Client.ADMIN, null, evidenceId,
                BiEventType.EVIDENCE_ON_CHAIN, effectiveOccurredAt, eventId);

        // 端侧: 按归属角色路由, 宽表未建的角色跳过 (渠道商/客户后续建表后在此扩展)
        switch (role) {
            case SUPPLIER -> {
                SupplierEvidenceOverviewDO supplierOverview = new SupplierEvidenceOverviewDO();
                supplierOverview.setEvidenceCount(1);
                eventWriteDomain.write(supplierOverview, AccountEnum.Client.SUPPLIER, accountId, evidenceId,
                        BiEventType.EVIDENCE_ON_CHAIN, effectiveOccurredAt, eventId);

                SupplierEvidenceTypeDO supplierType = new SupplierEvidenceTypeDO();
                supplierType.setBizType(bizType.getCode());
                supplierType.setEvidenceCount(1);
                eventWriteDomain.write(supplierType, AccountEnum.Client.SUPPLIER, accountId, evidenceId,
                        BiEventType.EVIDENCE_ON_CHAIN, effectiveOccurredAt, eventId);
            }
            default -> log.info("[BI][blockchain] 存证端侧写入跳过: 角色宽表未建, role : {}, evidenceId : {}",
                    role, evidenceId);
        }

        // 渠道商数据资源: 按 bizType 归集写数据集宽表(一次上链可双计多数据集) + 行级明细快照
        if (role == PurseEnum.User.CHANNEL) {
            writeChannelDataset(accountId, evidenceId, bizType, effectiveOccurredAt, eventId, storeId, bizNo, subject);
        }
    }

    /**
     * 渠道商数据集写入: 每个归集数据集各写一条宽表事实(+1)与一条明细快照
     *
     * <p>eventId 按数据集追加分片 (原 eventId + ":" + datasetType), 同一上链事件双计两个数据集时
     * 两行幂等键互不冲突; 未收录 bizType 返回空列表天然跳过</p>
     */
    private void writeChannelDataset(Long accountId, Long evidenceId, BizType bizType, LocalDateTime occurredAt,
                                     String eventId, Long storeId, String bizNo, String subject) {
        List<DatasetTypeEnum> datasets = DatasetTypeEnum.ofBizType(bizType);
        for (DatasetTypeEnum dataset : datasets) {
            String datasetEventId = eventId + ":" + dataset.getCode();

            ChannelDatasetDO row = new ChannelDatasetDO();
            row.setDatasetType(dataset);
            row.setStoreId(storeId);
            row.setRecordCount(1);
            row.setTrendDate(occurredAt.toLocalDate().toString());
            eventWriteDomain.write(row, AccountEnum.Client.CHANNEL, accountId, evidenceId,
                    BiEventType.EVIDENCE_ON_CHAIN, occurredAt, datasetEventId);

            ChannelDatasetRecordDO record = new ChannelDatasetRecordDO();
            record.setDatasetType(dataset);
            record.setStoreId(storeId);
            record.setBizType(bizType.getCode());
            record.setBizNo(bizNo);
            record.setSnapshot(subject);
            record.setId(IdWorker.getId());
            record.setClient(AccountEnum.Client.CHANNEL);
            record.setUserId(accountId);
            record.setFactId(evidenceId);
            record.setEventType(BiEventType.EVIDENCE_ON_CHAIN);
            record.setEventTime(occurredAt);
            record.setEventId(datasetEventId);
            try {
                datasetRecordDAO.insertIgnore(record);
            } catch (Exception e) {
                // 快照行失败不阻断宽表口径, 告警留痕
                log.error("[BI][blockchain] 数据集明细快照写入失败, evidenceId={}, dataset={}", evidenceId, dataset, e);
            }
        }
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
     * 公共校验: 归属账号与幂等键为必填事实归属
     *
     * @return true 表示校验通过
     */
    private boolean validateCommon(Long accountId, String eventId, String scene, Long factId) {
        if (accountId == null) {
            log.warn("[BI][blockchain] {}写入跳过: 归属账号为空, factId={}", scene, factId);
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
