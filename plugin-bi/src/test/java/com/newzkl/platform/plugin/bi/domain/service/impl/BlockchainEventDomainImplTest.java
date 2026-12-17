package com.newzkl.platform.plugin.bi.domain.service.impl;

import com.newzkl.platform.base.common.ddd.model.enums.blockchain.BlockchainEnum.BizType;
import com.newzkl.platform.base.common.ddd.model.enums.blockchain.BlockchainEnum.VerifyChannel;
import com.newzkl.platform.base.common.ddd.model.enums.blockchain.BlockchainEnum.VerifyResult;
import com.newzkl.platform.base.common.ddd.model.enums.account.AccountEnum;
import com.newzkl.platform.base.common.ddd.model.enums.finance.PurseEnum;
import com.newzkl.platform.plugin.bi.domain.service.BiEventWriteDomain;
import com.newzkl.platform.plugin.bi.infrastructure.dao.dataset.ChannelDatasetRecordDAO;
import com.newzkl.platform.plugin.bi.infrastructure.entity.BIBaseDO;
import com.newzkl.platform.plugin.bi.infrastructure.entity.channel.ChannelDatasetDO;
import com.newzkl.platform.plugin.bi.infrastructure.entity.dataset.ChannelDatasetRecordDO;
import com.newzkl.platform.plugin.bi.infrastructure.entity.admin.BlockchainOverviewDO;
import com.newzkl.platform.plugin.bi.model.enums.DatasetTypeEnum;
import com.newzkl.platform.plugin.bi.infrastructure.entity.admin.EvidenceTypeDO;
import com.newzkl.platform.plugin.bi.infrastructure.entity.admin.EvidenceVerifyDO;
import com.newzkl.platform.plugin.bi.infrastructure.entity.admin.OverviewDO;
import com.newzkl.platform.plugin.bi.infrastructure.entity.admin.TradeDO;
import com.newzkl.platform.plugin.bi.infrastructure.entity.supplier.SupplierEvidenceOverviewDO;
import com.newzkl.platform.plugin.bi.infrastructure.entity.supplier.SupplierEvidenceTypeDO;
import com.newzkl.platform.plugin.bi.model.enums.BiEventType;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.time.LocalDateTime;
import java.util.Arrays;
import java.util.HashSet;
import java.util.List;
import java.util.Objects;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.ArgumentMatchers.isNull;
import static org.mockito.ArgumentMatchers.same;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;

/**
 * {@code BlockchainEventDomainImpl} 事实级双写测试
 *
 * <p>纯 JUnit 5 + Mockito, 不启动 Spring。锁定: 一次调用同时写平台端与供应商端;
 * supplierId/eventId/bizType/result/channel 校验先于写入; 同一事件复用 eventId 与 occurredAt;
 * 校验失败时零写入。</p>
 */
@ExtendWith(MockitoExtension.class)
@DisplayName("存证链双写")
class BlockchainEventDomainImplTest {

    private static final Long SUPPLIER_ID = 7L;

    private static final Long CHANNEL_ID = 66L;

    private static final Integer ROLE_SUPPLIER = PurseEnum.User.SUPPLIER.getCode();

    private static final Integer ROLE_CHANNEL = PurseEnum.User.CHANNEL.getCode();

    private static final Long EVIDENCE_ID = 1001L;

    private static final Long CERT_ID = 9001L;

    private static final BizType BIZ_TYPE = BizType.ORDER_PAY;

    private static final LocalDateTime OCCURRED_AT = LocalDateTime.of(2026, 10, 28, 10, 0);

    private static final String EVENT_ID = "evt-1";

    private static final String CERT_EVENT_ID = "cert-evt-1";

    private static final String VERIFY_EVENT_ID = "verify-evt-1";

    private static final VerifyChannel CHANNEL_SCAN = VerifyChannel.CONSUMER_SCAN;

    private static final VerifyChannel CHANNEL_AUDIT = VerifyChannel.PLATFORM;

    private static final VerifyResult RESULT_PASS = VerifyResult.PASS;

    private static final VerifyResult RESULT_FAIL = VerifyResult.FAIL;

    @Mock
    private BiEventWriteDomain eventWriteDomain;

    @Mock
    private ChannelDatasetRecordDAO datasetRecordDAO;

    private BlockchainEventDomainImpl blockchainEventDomain;

    @BeforeEach
    void setUp() {
        blockchainEventDomain = new BlockchainEventDomainImpl(eventWriteDomain, datasetRecordDAO);
    }

    @Test
    @DisplayName("存证一次调用写平台四张表(存证看板2 + 首页2)与供应商两张表")
    void shouldDualWriteEvidence() {
        blockchainEventDomain.onEvidenceOnChain(ROLE_SUPPLIER, SUPPLIER_ID, EVIDENCE_ID, BIZ_TYPE, OCCURRED_AT, EVENT_ID, null, null, null);

        List<BIBaseDO> rows = captureRows(6);
        assertAdminOverviewRow(rows);
        assertAdminHomeRows(rows);

        SupplierEvidenceOverviewDO supplierOverview = row(rows, SupplierEvidenceOverviewDO.class);
        assertEquals(1, supplierOverview.getEvidenceCount());
        verifyWrite(supplierOverview, AccountEnum.Client.SUPPLIER, SUPPLIER_ID, EVIDENCE_ID,
                BiEventType.EVIDENCE_ON_CHAIN, EVENT_ID);

        SupplierEvidenceTypeDO supplierType = row(rows, SupplierEvidenceTypeDO.class);
        assertEquals(BIZ_TYPE.getCode(), supplierType.getBizType());
        assertEquals(1, supplierType.getEvidenceCount());
        verifyWrite(supplierType, AccountEnum.Client.SUPPLIER, SUPPLIER_ID, EVIDENCE_ID,
                BiEventType.EVIDENCE_ON_CHAIN, EVENT_ID);
    }

    /** 平台存证看板: 总览 + 类型分布 */
    private void assertAdminOverviewRow(List<BIBaseDO> rows) {
        BlockchainOverviewDO adminOverview = row(rows, BlockchainOverviewDO.class);
        assertEquals(1, adminOverview.getEvidenceCount());
        verifyWrite(adminOverview, AccountEnum.Client.ADMIN, null, EVIDENCE_ID,
                BiEventType.EVIDENCE_ON_CHAIN, EVENT_ID);

        EvidenceTypeDO adminType = row(rows, EvidenceTypeDO.class);
        assertEquals(BIZ_TYPE.getCode(), adminType.getBizType());
        assertEquals(1, adminType.getEvidenceCount());
        verifyWrite(adminType, AccountEnum.Client.ADMIN, null, EVIDENCE_ID,
                BiEventType.EVIDENCE_ON_CHAIN, EVENT_ID);
    }

    /** 平台首页: 实时概况存证数 + 近7日趋势上链量 */
    private void assertAdminHomeRows(List<BIBaseDO> rows) {
        OverviewDO overview = row(rows, OverviewDO.class);
        assertEquals(1, overview.getEvidenceCount());
        verifyWrite(overview, AccountEnum.Client.ADMIN, null, EVIDENCE_ID,
                BiEventType.EVIDENCE_ON_CHAIN, EVENT_ID);

        TradeDO trade = row(rows, TradeDO.class);
        assertEquals(1, trade.getOnChainCount());
        verifyWrite(trade, AccountEnum.Client.ADMIN, null, EVIDENCE_ID,
                BiEventType.EVIDENCE_ON_CHAIN, EVENT_ID);
    }

    @Test
    @DisplayName("归属账号缺失时存证零写入")
    void shouldSkipEvidenceWhenAccountIdMissing() {
        blockchainEventDomain.onEvidenceOnChain(ROLE_SUPPLIER, null, EVIDENCE_ID, BIZ_TYPE, OCCURRED_AT, EVENT_ID, null, null, null);

        verifyNoInteractions(eventWriteDomain);
    }

    @Test
    @DisplayName("事件ID为空时存证零写入")
    void shouldSkipEvidenceWhenEventIdBlank() {
        blockchainEventDomain.onEvidenceOnChain(ROLE_SUPPLIER, SUPPLIER_ID, EVIDENCE_ID, BIZ_TYPE, OCCURRED_AT, " ", null, null, null);

        verifyNoInteractions(eventWriteDomain);
    }

    @Test
    @DisplayName("存证类型为空时存证零写入")
    void shouldSkipEvidenceWhenBizTypeMissing() {
        blockchainEventDomain.onEvidenceOnChain(ROLE_SUPPLIER, SUPPLIER_ID, EVIDENCE_ID, null, OCCURRED_AT, EVENT_ID, null, null, null);

        verifyNoInteractions(eventWriteDomain);
    }

    @Test
    @DisplayName("归属角色非法时存证零写入")
    void shouldSkipEvidenceWhenRoleInvalid() {
        blockchainEventDomain.onEvidenceOnChain(9, SUPPLIER_ID, EVIDENCE_ID, BIZ_TYPE, OCCURRED_AT, EVENT_ID, null, null, null);

        verifyNoInteractions(eventWriteDomain);
    }

    @Test
    @DisplayName("渠道商归属记录写平台端四张表, 并按 bizType 双计数据集宽表与明细快照")
    void shouldWriteChannelDatasetWhenRoleChannel() {
        blockchainEventDomain.onEvidenceOnChain(ROLE_CHANNEL, CHANNEL_ID, EVIDENCE_ID, BIZ_TYPE, OCCURRED_AT, EVENT_ID, null, null, null);

        // 平台四张 + 数据集双计 (订单+消费) 两条宽表
        List<BIBaseDO> rows = captureRows(6);
        assertAdminOverviewRow(rows);
        assertAdminHomeRows(rows);

        List<ChannelDatasetDO> datasetRows = rows.stream()
                .filter(ChannelDatasetDO.class::isInstance)
                .map(ChannelDatasetDO.class::cast)
                .toList();
        assertEquals(2, datasetRows.size());
        assertTrue(datasetRows.stream().allMatch(r -> r.getRecordCount() == 1));
        assertTrue(datasetRows.stream().anyMatch(r -> r.getDatasetType() == DatasetTypeEnum.ORDER));
        assertTrue(datasetRows.stream().anyMatch(r -> r.getDatasetType() == DatasetTypeEnum.CONSUMPTION));
        // 数据集行幂等键按数据集分片, 双计互不冲突
        verify(eventWriteDomain).write(same(datasetRows.get(0)), eq(AccountEnum.Client.CHANNEL), eq(CHANNEL_ID),
                eq(EVIDENCE_ID), eq(BiEventType.EVIDENCE_ON_CHAIN), eq(OCCURRED_AT), eq(EVENT_ID + ":" + datasetRows.get(0).getDatasetType().getCode()));

        // 明细快照双行
        verify(datasetRecordDAO, times(2)).insertIgnore(any(ChannelDatasetRecordDO.class));
    }

    @Test
    @DisplayName("证书一次调用写平台与供应商总览")
    void shouldDualWriteCertificate() {
        blockchainEventDomain.onCertificateIssued(SUPPLIER_ID, CERT_ID, OCCURRED_AT, CERT_EVENT_ID);

        List<BIBaseDO> rows = captureRows(2);
        BlockchainOverviewDO adminOverview = row(rows, BlockchainOverviewDO.class);
        assertEquals(1, adminOverview.getCertIssueCount());
        verifyWrite(adminOverview, AccountEnum.Client.ADMIN, null, CERT_ID,
                BiEventType.EVIDENCE_CERT_ISSUE, CERT_EVENT_ID);

        SupplierEvidenceOverviewDO supplierOverview = row(rows, SupplierEvidenceOverviewDO.class);
        assertEquals(1, supplierOverview.getCertIssueCount());
        verifyWrite(supplierOverview, AccountEnum.Client.SUPPLIER, SUPPLIER_ID, CERT_ID,
                BiEventType.EVIDENCE_CERT_ISSUE, CERT_EVENT_ID);
    }

    @Test
    @DisplayName("供应商账号缺失时证书零写入")
    void shouldSkipCertificateWhenSupplierIdMissing() {
        blockchainEventDomain.onCertificateIssued(null, CERT_ID, OCCURRED_AT, CERT_EVENT_ID);

        verifyNoInteractions(eventWriteDomain);
    }

    @Test
    @DisplayName("事件ID为空时证书零写入")
    void shouldSkipCertificateWhenEventIdBlank() {
        blockchainEventDomain.onCertificateIssued(SUPPLIER_ID, CERT_ID, OCCURRED_AT, " ");

        verifyNoInteractions(eventWriteDomain);
    }

    @Test
    @DisplayName("核验通过一次调用写平台总览、平台明细与供应商总览")
    void shouldDualWriteVerifyPass() {
        blockchainEventDomain.onVerifyQueried(SUPPLIER_ID, EVIDENCE_ID, CHANNEL_SCAN, RESULT_PASS,
                OCCURRED_AT, VERIFY_EVENT_ID);

        List<BIBaseDO> rows = captureRows(3);
        BlockchainOverviewDO adminOverview = row(rows, BlockchainOverviewDO.class);
        assertEquals(1, adminOverview.getVerifyCount());
        verifyWrite(adminOverview, AccountEnum.Client.ADMIN, null, EVIDENCE_ID,
                BiEventType.EVIDENCE_VERIFY, VERIFY_EVENT_ID);

        EvidenceVerifyDO verify = row(rows, EvidenceVerifyDO.class);
        assertEquals(CHANNEL_SCAN.getCode(), verify.getVerifyChannel());
        assertEquals(RESULT_PASS.getCode(), verify.getVerifyResult());
        assertEquals(1, verify.getVerifyCount());
        verifyWrite(verify, AccountEnum.Client.ADMIN, null, EVIDENCE_ID,
                BiEventType.EVIDENCE_VERIFY, VERIFY_EVENT_ID);

        SupplierEvidenceOverviewDO supplierOverview = row(rows, SupplierEvidenceOverviewDO.class);
        assertEquals(1, supplierOverview.getVerifyCount());
        verifyWrite(supplierOverview, AccountEnum.Client.SUPPLIER, SUPPLIER_ID, EVIDENCE_ID,
                BiEventType.EVIDENCE_VERIFY, VERIFY_EVENT_ID);
    }

    @Test
    @DisplayName("核验异常拦截一次调用写三行")
    void shouldDualWriteVerifyFail() {
        blockchainEventDomain.onVerifyQueried(SUPPLIER_ID, EVIDENCE_ID, CHANNEL_AUDIT, RESULT_FAIL,
                OCCURRED_AT, VERIFY_EVENT_ID);

        List<BIBaseDO> rows = captureRows(3);
        BlockchainOverviewDO adminOverview = row(rows, BlockchainOverviewDO.class);
        assertEquals(1, adminOverview.getVerifyCount());
        verifyWrite(adminOverview, AccountEnum.Client.ADMIN, null, EVIDENCE_ID,
                BiEventType.EVIDENCE_VERIFY_FAILED, VERIFY_EVENT_ID);

        EvidenceVerifyDO verify = row(rows, EvidenceVerifyDO.class);
        assertEquals(CHANNEL_AUDIT.getCode(), verify.getVerifyChannel());
        assertEquals(RESULT_FAIL.getCode(), verify.getVerifyResult());
        verifyWrite(verify, AccountEnum.Client.ADMIN, null, EVIDENCE_ID,
                BiEventType.EVIDENCE_VERIFY_FAILED, VERIFY_EVENT_ID);

        SupplierEvidenceOverviewDO supplierOverview = row(rows, SupplierEvidenceOverviewDO.class);
        assertEquals(1, supplierOverview.getVerifyCount());
        verifyWrite(supplierOverview, AccountEnum.Client.SUPPLIER, SUPPLIER_ID, EVIDENCE_ID,
                BiEventType.EVIDENCE_VERIFY_FAILED, VERIFY_EVENT_ID);
    }

    @Test
    @DisplayName("核验结果非法时零写入")
    void shouldSkipVerifyWhenResultInvalid() {
        for (Integer result : Arrays.asList(null, 0, 3)) {
            blockchainEventDomain.onVerifyQueried(SUPPLIER_ID, EVIDENCE_ID, CHANNEL_SCAN,
                    VerifyResult.getByCode(result), OCCURRED_AT, VERIFY_EVENT_ID);
        }

        verifyNoInteractions(eventWriteDomain);
    }

    @Test
    @DisplayName("核验渠道非法时零写入")
    void shouldSkipVerifyWhenChannelInvalid() {
        for (Integer channel : Arrays.asList(null, 0, 99)) {
            blockchainEventDomain.onVerifyQueried(SUPPLIER_ID, EVIDENCE_ID,
                    VerifyChannel.getByCode(channel), RESULT_PASS,
                    OCCURRED_AT, VERIFY_EVENT_ID);
        }

        verifyNoInteractions(eventWriteDomain);
    }

    @Test
    @DisplayName("供应商账号缺失时核验零写入")
    void shouldSkipVerifyWhenSupplierIdMissing() {
        blockchainEventDomain.onVerifyQueried(null, EVIDENCE_ID, CHANNEL_SCAN, RESULT_PASS,
                OCCURRED_AT, VERIFY_EVENT_ID);

        verifyNoInteractions(eventWriteDomain);
    }

    @Test
    @DisplayName("事件ID为空时核验零写入")
    void shouldSkipVerifyWhenEventIdBlank() {
        blockchainEventDomain.onVerifyQueried(SUPPLIER_ID, EVIDENCE_ID, CHANNEL_SCAN, RESULT_PASS,
                OCCURRED_AT, " ");

        verifyNoInteractions(eventWriteDomain);
    }

    @Test
    @DisplayName("业务时间为空时所有行使用同一个退化时间")
    void shouldUseSameOccurredAtWhenInputMissing() {
        blockchainEventDomain.onEvidenceOnChain(ROLE_SUPPLIER, SUPPLIER_ID, EVIDENCE_ID, BIZ_TYPE, null, EVENT_ID, null, null, null);

        ArgumentCaptor<LocalDateTime> timeCaptor = ArgumentCaptor.forClass(LocalDateTime.class);
        verify(eventWriteDomain, times(6)).write(any(), any(), any(), any(), any(), timeCaptor.capture(), any());
        assertSameTime(timeCaptor.getAllValues());
    }

    @Test
    @DisplayName("证书业务时间为空时两行使用同一个退化时间")
    void shouldUseSameOccurredAtForCertificateWhenInputMissing() {
        blockchainEventDomain.onCertificateIssued(SUPPLIER_ID, CERT_ID, null, CERT_EVENT_ID);

        ArgumentCaptor<LocalDateTime> timeCaptor = ArgumentCaptor.forClass(LocalDateTime.class);
        verify(eventWriteDomain, times(2)).write(any(), any(), any(), any(), any(), timeCaptor.capture(), any());
        assertSameTime(timeCaptor.getAllValues());
    }

    @Test
    @DisplayName("核验业务时间为空时三行使用同一个退化时间")
    void shouldUseSameOccurredAtForVerifyWhenInputMissing() {
        blockchainEventDomain.onVerifyQueried(SUPPLIER_ID, EVIDENCE_ID, CHANNEL_SCAN, RESULT_PASS,
                null, VERIFY_EVENT_ID);

        ArgumentCaptor<LocalDateTime> timeCaptor = ArgumentCaptor.forClass(LocalDateTime.class);
        verify(eventWriteDomain, times(3)).write(any(), any(), any(), any(), any(), timeCaptor.capture(), any());
        assertSameTime(timeCaptor.getAllValues());
    }

    private void assertSameTime(List<LocalDateTime> times) {
        assertTrue(times.stream().allMatch(Objects::nonNull));
        assertEquals(1, new HashSet<>(times).size());
    }

    private List<BIBaseDO> captureRows(int times) {
        ArgumentCaptor<BIBaseDO> captor = ArgumentCaptor.forClass(BIBaseDO.class);
        verify(eventWriteDomain, times(times)).write(captor.capture(), any(), any(), any(), any(), any(), any());
        return captor.getAllValues();
    }

    private void verifyWrite(BIBaseDO entity, AccountEnum.Client client, Long userId, Long factId,
                             BiEventType eventType, String eventId) {
        verify(eventWriteDomain).write(same(entity), eq(client), userId == null ? isNull() : eq(userId),
                eq(factId), eq(eventType), eq(OCCURRED_AT), eq(eventId));
    }

    private <T extends BIBaseDO> T row(List<BIBaseDO> rows, Class<T> type) {
        return rows.stream()
                .filter(type::isInstance)
                .map(type::cast)
                .findFirst()
                .orElseThrow(() -> new AssertionError("missing row type: " + type.getSimpleName()));
    }
}
