package com.newzkl.platform.plugin.bi.domain.service.impl;

import com.newzkl.platform.base.common.ddd.infrastructure.mybatis.model.BizCountMap;
import com.newzkl.platform.base.common.ddd.model.enums.blockchain.BlockchainEnum;
import com.newzkl.platform.base.common.ddd.model.query.QuerySupport;
import com.newzkl.platform.plugin.bi.domain.adapt.api.DatasetEvidenceApi;
import com.newzkl.platform.plugin.bi.domain.service.AdminStatDomain;
import com.newzkl.platform.plugin.bi.domain.service.BiStatSumDomain;
import com.newzkl.platform.plugin.bi.domain.service.BlockchainStatDomain;
import com.newzkl.platform.plugin.bi.infrastructure.entity.admin.OverviewDO;
import com.newzkl.platform.plugin.bi.infrastructure.entity.admin.ParticipantTypeDO;
import com.newzkl.platform.plugin.bi.model.enums.BiStatRange;
import com.newzkl.platform.plugin.bi.model.res.admin.AiOverviewRes;
import com.newzkl.platform.plugin.bi.model.res.admin.AiTodayCallCountRes;
import com.newzkl.platform.plugin.bi.model.res.admin.BlockchainOverviewRes;
import com.newzkl.platform.plugin.bi.model.res.admin.EvidenceDataStatRes;
import com.newzkl.platform.plugin.bi.model.res.admin.EvidenceTypeItemRes;
import com.newzkl.platform.plugin.bi.model.res.admin.VerifyQueryStatRes;
import com.newzkl.platform.plugin.bi.model.res.platform.AiWorkbenchLandingRes;
import com.newzkl.platform.plugin.bi.model.res.platform.PlatformEvidenceRes;
import com.newzkl.platform.plugin.bi.model.res.platform.PlatformHomePageRes;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.math.BigDecimal;
import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import org.mockito.ArgumentMatchers;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.lenient;
import static org.mockito.Mockito.when;

/**
 * {@code PlatformEvidenceStatDomainImpl} 平台级存证总览组装测试
 *
 * <p>锁定: 平台数字与 admin 区块链统计同源、主体/门店/会员消费/AI 创作全部取自 BI 宽表累计、
 * B1/B2 与 F6 无数据源字段保持 null</p>
 */
@ExtendWith(MockitoExtension.class)
@DisplayName("平台可信存证网络统计领域")
class PlatformEvidenceStatDomainImplTest {

    @Mock
    private BlockchainStatDomain blockchainStatDomain;

    @Mock
    private BiStatSumDomain biStatSumDomain;

    @Mock
    private AdminStatDomain adminStatDomain;

    @Mock
    private DatasetEvidenceApi datasetEvidenceApi;

    private PlatformEvidenceStatDomainImpl domain;

    @BeforeEach
    void setUp() {
        domain = new PlatformEvidenceStatDomainImpl(blockchainStatDomain, biStatSumDomain, adminStatDomain, datasetEvidenceApi);
    }

    @Test
    @DisplayName("平台总览与 admin 区块链统计同源, 主体/会员消费/AI 创作按 BI 宽表累计求和")
    void shouldAssemblePlatformEvidenceFromBlockchainDomain() {
        BlockchainOverviewRes overview = new BlockchainOverviewRes();
        overview.setTotalEvidenceCount(100L);
        overview.setTotalCertCount(30L);
        overview.setTotalVerifyCount(50L);
        EvidenceDataStatRes dataStat = new EvidenceDataStatRes();
        dataStat.setTypeDistribution(typeDistribution());
        VerifyQueryStatRes verifyStat = new VerifyQueryStatRes();
        verifyStat.setTotalPassRate(BigDecimal.valueOf(99.50));
        when(blockchainStatDomain.overview()).thenReturn(overview);
        when(blockchainStatDomain.evidenceStatistics()).thenReturn(dataStat);
        when(blockchainStatDomain.verifyStatistics()).thenReturn(verifyStat);
        // 主体累计(四类全量) 与 门店主体(participant_type=4)
        when(biStatSumDomain.sum(eq(ParticipantTypeDO.class), ArgumentMatchers.<Long>isNull(), eq(BiStatRange.TOTAL),
                any(QuerySupport.class))).thenReturn(countMap("participant_count", 26L));
        when(biStatSumDomain.sum(eq(ParticipantTypeDO.class), eq(Map.of("participant_type", 4)),
                eq(BiStatRange.TOTAL), any(QuerySupport.class))).thenReturn(countMap("participant_count", 7L));
        // 会员与消费: 概览宽表 member_count + pay_order_count
        BizCountMap overviewMap = new BizCountMap();
        overviewMap.add(Map.of("member_count", 400L, "pay_order_count", 600L));
        when(biStatSumDomain.sum(eq(OverviewDO.class), ArgumentMatchers.<Long>isNull(), eq(BiStatRange.TOTAL),
                any(QuerySupport.class))).thenReturn(overviewMap);
        // AI 创作: 复用 AI 概览累计口径
        AiOverviewRes aiOverview = new AiOverviewRes();
        aiOverview.setCallCount(200);
        when(adminStatDomain.aiOverview(any())).thenReturn(aiOverview);

        PlatformEvidenceRes res = domain.platformEvidence();

        assertEquals(100L, res.getTotalEvidenceCount());
        assertEquals(30L, res.getCertIssueCount());
        assertEquals(50L, res.getVerifyCount());
        assertEquals(7L, res.getStoreOpenCount());
        assertEquals(0, BigDecimal.valueOf(99.50).compareTo(res.getVerifyPassRate()));
        assertEquals(6, res.getEvidenceTypeList().size());
        // 接入经营主体 = 主体宽表四类累计 26
        assertEquals(26L, res.getParticipantCount());
        // 汇聚业务记录 = 成功上链100 + AI创作200
        assertEquals(300L, res.getAggregateRecordCount());
        // 订单与支付 = 支付20 + 确认收货30 + 结算40
        assertEquals(90L, res.getOrderPayCount());
        // 商品与内容 = 商品审核通过10
        assertEquals(10L, res.getGoodsContentCount());
        // 物流与履约 = 发货60 + 签收70
        assertEquals(130L, res.getLogisticsCount());
        // 会员与消费 = 会员400 + 支付成功600
        assertEquals(1000L, res.getMemberConsumeCount());
        assertEquals(200L, res.getAiCreationCount());
    }

    @Test
    @DisplayName("B1/B2 与 F6 无数据源字段保持 null, BI 无数据时读数为 0")
    void shouldKeepNullFieldsBeforeDataTasks() {
        when(blockchainStatDomain.overview()).thenReturn(new BlockchainOverviewRes());
        when(blockchainStatDomain.evidenceStatistics()).thenReturn(new EvidenceDataStatRes());
        when(blockchainStatDomain.verifyStatistics()).thenReturn(new VerifyQueryStatRes());
        // BI 宽表无数据: sum 返回 null, AI 概览无数据返回 0
        lenient().when(biStatSumDomain.sum(eq(ParticipantTypeDO.class), ArgumentMatchers.<Long>isNull(),
                eq(BiStatRange.TOTAL), any(QuerySupport.class))).thenReturn(null);
        lenient().when(biStatSumDomain.sum(eq(ParticipantTypeDO.class), ArgumentMatchers.<Map<String, Object>>any(),
                eq(BiStatRange.TOTAL), any(QuerySupport.class))).thenReturn(null);
        lenient().when(biStatSumDomain.sum(eq(OverviewDO.class), ArgumentMatchers.<Long>isNull(),
                eq(BiStatRange.TOTAL), any(QuerySupport.class))).thenReturn(null);
        lenient().when(adminStatDomain.aiOverview(any())).thenReturn(new AiOverviewRes());

        PlatformEvidenceRes res = domain.platformEvidence();

        // B1(存证对象去重) / B2(证书分类) 未就绪
        assertNull(res.getEvidenceObjectCount());
        assertNull(res.getCertTypeList());
        // F6: 门店所有权/数据资源持有权开通数平台无对应数据源
        assertNull(res.getStoreOwnershipOpenCount());
        assertNull(res.getDataResourceOpenCount());
        // BI 无数据退化 0
        assertEquals(0L, res.getStoreOpenCount());
        assertEquals(0L, res.getParticipantCount());
        assertEquals(0L, res.getMemberConsumeCount());
        assertEquals(0L, res.getAiCreationCount());
    }

    @Test
    @DisplayName("数字底座首页复用平台总览聚合, 口径未定义字段保持 null")
    void shouldAssembleHomePageFromPlatformEvidence() {
        BlockchainOverviewRes overview = new BlockchainOverviewRes();
        overview.setTotalEvidenceCount(100L);
        overview.setTotalVerifyCount(50L);
        EvidenceDataStatRes dataStat = new EvidenceDataStatRes();
        VerifyQueryStatRes verifyStat = new VerifyQueryStatRes();
        when(blockchainStatDomain.overview()).thenReturn(overview);
        when(blockchainStatDomain.evidenceStatistics()).thenReturn(dataStat);
        when(blockchainStatDomain.verifyStatistics()).thenReturn(verifyStat);
        when(biStatSumDomain.sum(eq(ParticipantTypeDO.class), ArgumentMatchers.<Long>isNull(),
                eq(BiStatRange.TOTAL), any(QuerySupport.class))).thenReturn(countMap("participant_count", 26L));
        when(biStatSumDomain.sum(eq(ParticipantTypeDO.class), eq(Map.of("participant_type", 4)),
                eq(BiStatRange.TOTAL), any(QuerySupport.class))).thenReturn(countMap("participant_count", 7L));
        when(biStatSumDomain.sum(eq(OverviewDO.class), ArgumentMatchers.<Long>isNull(),
                eq(BiStatRange.TOTAL), any(QuerySupport.class))).thenReturn(null);
        when(adminStatDomain.aiOverview(any())).thenReturn(new AiOverviewRes());

        PlatformHomePageRes res = domain.homePage();

        assertEquals(26L, res.getParticipantCount());
        assertEquals(7L, res.getStoreOpenCount());
        assertEquals(100L, res.getEvidenceCount());
        assertEquals(50L, res.getVerifyCount());
        // 汇聚业务记录 = 成功上链100 + AI创作0
        assertEquals(100L, res.getAggregateRecordCount());
        // 多源接入与接入经营主体同口径(口径表 #16)
        assertEquals(26L, res.getMultiSourceCount());
        // 口径未定义/依赖未落地: 确认率/门店所有权/数据资源持有权/证书数据/行为与可信/数据治理
        assertNull(res.getConfirmRate());
        assertNull(res.getStoreOwnershipOpenCount());
        assertNull(res.getDataResourceOpenCount());
        assertNull(res.getCertDataCount());
        assertNull(res.getBehaviorEvidenceCount());
        assertNull(res.getGovernanceCount());
    }

    /**
     * 构造单行聚合结果
     *
     * @param field 聚合字段名
     * @param value 聚合值
     * @return 单行合计 Map
     */
    /**
     * AI 工作台落地页三卡片: 供应商主体累计 + 存证总览累计 + 当日 AI 调用合计
     */
    @Test
    @DisplayName("AI 工作台落地页: 供应商/链上存证/今日AI生成三口径各归其源")
    void aiWorkbenchLanding() {
        BlockchainOverviewRes overview = new BlockchainOverviewRes();
        overview.setTotalEvidenceCount(100L);
        when(blockchainStatDomain.overview()).thenReturn(overview);
        when(biStatSumDomain.sum(eq(ParticipantTypeDO.class), eq(Map.of("participant_type", 1)),
                eq(BiStatRange.TOTAL), any(QuerySupport.class))).thenReturn(countMap("participant_count", 13L));
        AiTodayCallCountRes today = new AiTodayCallCountRes();
        today.setCallCount(66);
        when(adminStatDomain.todayCallCount(any())).thenReturn(today);
        when(datasetEvidenceApi.latestBlockHeight()).thenReturn(888L);

        AiWorkbenchLandingRes res = domain.aiWorkbenchLanding();

        // 入驻供应商 = 主体宽表供应商主体(participant_type=1)累计
        assertEquals(13L, res.getSupplierCount());
        // 链上存证 = 存证总览累计
        assertEquals(100L, res.getEvidenceCount());
        // 今日 AI 生成 = AI 概览实时宽表当日 call_count
        assertEquals(66L, res.getTodayAiCount());
        // 数据资产登记 = 数据集宽表 record_count 累计, 未打桩归 0
        assertEquals(0L, res.getDataAssetCount());
        // 区块高度 = 存证域端口直查最新高度
        assertEquals(888L, res.getBlockHeight());
    }

    /**
     * AI 工作台落地页: 三源全空归零不抛错
     */
    @Test
    @DisplayName("AI 工作台落地页: 三源无数据全归 0")
    void aiWorkbenchLandingEmpty() {
        when(blockchainStatDomain.overview()).thenReturn(null);
        when(biStatSumDomain.sum(eq(ParticipantTypeDO.class), ArgumentMatchers.<Map<String, Object>>any(),
                ArgumentMatchers.<BiStatRange>any(), any(QuerySupport.class))).thenReturn(null);
        when(adminStatDomain.todayCallCount(any())).thenReturn(null);

        AiWorkbenchLandingRes res = domain.aiWorkbenchLanding();

        assertEquals(0L, res.getSupplierCount());
        assertEquals(0L, res.getEvidenceCount());
        assertEquals(0L, res.getTodayAiCount());
    }

    private BizCountMap countMap(String field, Long value) {
        BizCountMap countMap = new BizCountMap();
        countMap.add(Map.of(field, value));
        return countMap;
    }

    /**
     * 构造类型分布样例
     *
     * @return 六类存证计数
     */
    private List<EvidenceTypeItemRes> typeDistribution() {
        return List.of(
                item(BlockchainEnum.BizType.GOODS_AUDIT, 10L),
                item(BlockchainEnum.BizType.ORDER_PAY, 20L),
                item(BlockchainEnum.BizType.LOGISTICS_DELIVERY, 60L),
                item(BlockchainEnum.BizType.LOGISTICS_SIGNED, 70L),
                item(BlockchainEnum.BizType.ORDER_RECEIVE, 30L),
                item(BlockchainEnum.BizType.ORDER_SETTLE, 40L));
    }

    /**
     * 构造单项分布
     *
     * @param type  存证类型
     * @param count 记录数
     * @return 分布项
     */
    private EvidenceTypeItemRes item(BlockchainEnum.BizType type, Long count) {
        EvidenceTypeItemRes item = new EvidenceTypeItemRes();
        item.setType(type);
        item.setCount(count);
        return item;
    }
}
