package com.newzkl.platform.plugin.bi.domain.service.impl;

import com.newzkl.platform.base.common.core.model.money.Money;
import com.newzkl.platform.base.common.core.utils.common.TransferUtils;
import com.newzkl.platform.plugin.bi.domain.adapt.repository.StoreDisplayRepository;
import com.newzkl.platform.plugin.bi.model.dto.StoreDisplayPaceDTO;
import com.newzkl.platform.plugin.bi.model.dto.StoreDisplayStoreDTO;
import com.newzkl.platform.plugin.bi.model.dto.StoreDisplayStrategyDTO;
import com.newzkl.platform.plugin.bi.model.enums.DatasetTypeEnum;
import com.newzkl.platform.plugin.bi.model.enums.StoreDisplayTypeEnum;
import com.newzkl.platform.plugin.bi.model.res.channel.DatasetSummaryRes;
import com.newzkl.platform.plugin.bi.model.res.store.StoreDataflowRes;
import com.newzkl.platform.plugin.bi.model.res.store.StoreHomeOverviewRes;
import com.newzkl.platform.plugin.bi.model.res.store.StoreOnchainSummaryRes;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Random;
import java.util.Set;
import java.util.stream.Collectors;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

/**
 * {@link StoreDisplayDomainImpl} 纯 Mockito 单测(不起 Spring)
 *
 * <p>覆盖:growTick 固定随机种子抽样个数/候选过滤/返回值语义, isSelectedStore 缓存命中/回填/删除失效,
 * overlay* 全家族深拷贝(不修改传入 real 对象任何字段)与叠加口径</p>
 *
 * @author noah
 */
@ExtendWith(MockitoExtension.class)
@DisplayName("门店展示配置领域逻辑")
class StoreDisplayDomainImplTest {

    /** 固定随机种子(抽样结果可复现) */
    private static final long SEED = 42L;

    @Mock
    private StoreDisplayRepository repository;

    private StoreDisplayDomainImpl domain;

    @BeforeEach
    void setUp() {
        domain = new StoreDisplayDomainImpl(repository, new Random(SEED));
    }

    private StoreDisplayStrategyDTO strategy(StoreDisplayTypeEnum type, Boolean enabled, Long demoValue, Integer growthValue) {
        return StoreDisplayStrategyDTO.builder()
                .typeCode(type)
                .typeName(type.getDesc())
                .enabled(enabled)
                .demoValue(demoValue)
                .growthValue(growthValue)
                .sort(type.ordinal())
                .build();
    }

    private StoreDisplayStoreDTO store(Long storeId, String storeName) {
        return StoreDisplayStoreDTO.builder().storeId(storeId).storeName(storeName).build();
    }

    private StoreDisplayPaceDTO pace(Integer intervalSeconds, Integer randomCount) {
        return StoreDisplayPaceDTO.builder().intervalSeconds(intervalSeconds).randomCount(randomCount).build();
    }

    // ==================== growTick ====================

    @Test
    @DisplayName("growTick 固定随机种子下抽中个数 = pace.randomCount, 值 = 原演示值 + 增长值")
    void growTickSamplesExactlyRandomCountWithFixedSeed() {
        List<StoreDisplayStrategyDTO> rows = List.of(
                strategy(StoreDisplayTypeEnum.PAGE_EXPOSE, true, 10L, 1),
                strategy(StoreDisplayTypeEnum.PAGE_VIEW, true, 20L, 2),
                strategy(StoreDisplayTypeEnum.VISITOR_UV, true, 30L, 3),
                strategy(StoreDisplayTypeEnum.GOODS_VISIT, true, 40L, 4),
                strategy(StoreDisplayTypeEnum.GOODS_COLLECT, true, 50L, 5));
        when(repository.getPace()).thenReturn(pace(5, 2));
        when(repository.listStrategies()).thenReturn(rows);

        boolean hit = domain.growTick();

        // 与实现同种子同候选池复现抽样结果
        List<StoreDisplayStrategyDTO> shuffled = new ArrayList<>(rows);
        Collections.shuffle(shuffled, new Random(SEED));
        Set<String> expectedCodes = shuffled.subList(0, 2).stream()
                .map(item -> item.getTypeCode().name())
                .collect(Collectors.toSet());

        ArgumentCaptor<String> codeCaptor = ArgumentCaptor.forClass(String.class);
        ArgumentCaptor<Long> valueCaptor = ArgumentCaptor.forClass(Long.class);
        verify(repository, times(2)).updateDemoValue(codeCaptor.capture(), valueCaptor.capture());
        assertEquals(expectedCodes, Set.copyOf(codeCaptor.getAllValues()));
        for (int i = 0; i < codeCaptor.getAllValues().size(); i++) {
            // 值语义: 累计演示值 = 原值 + 单次增长值
            StoreDisplayTypeEnum type = StoreDisplayTypeEnum.valueOf(codeCaptor.getAllValues().get(i));
            StoreDisplayStrategyDTO row = rows.stream().filter(item -> item.getTypeCode() == type).findFirst().orElseThrow();
            assertEquals(row.getDemoValue() + row.getGrowthValue(), valueCaptor.getAllValues().get(i));
        }
        assertTrue(hit);
    }

    @Test
    @DisplayName("growTick 只抽 enabled 且 growthValue>0 的候选, 停用/增长非正的项不参与")
    void growTickFiltersCandidatesByEnabledAndPositiveGrowth() {
        List<StoreDisplayStrategyDTO> rows = List.of(
                strategy(StoreDisplayTypeEnum.PAGE_EXPOSE, true, 10L, 1),
                strategy(StoreDisplayTypeEnum.PAGE_VIEW, true, 20L, 2),
                strategy(StoreDisplayTypeEnum.VISITOR_UV, true, 30L, 3),
                strategy(StoreDisplayTypeEnum.ADD_CART, false, 60L, 6),
                strategy(StoreDisplayTypeEnum.SETTLE, true, 70L, 0),
                strategy(StoreDisplayTypeEnum.BUYER_COUNT, true, 80L, null));
        when(repository.getPace()).thenReturn(pace(5, 10));
        when(repository.listStrategies()).thenReturn(rows);

        boolean hit = domain.growTick();

        // randomCount(10) > 候选数(3) 时全部候选抽中, 恰好 3 次
        ArgumentCaptor<String> codeCaptor = ArgumentCaptor.forClass(String.class);
        ArgumentCaptor<Long> valueCaptor = ArgumentCaptor.forClass(Long.class);
        verify(repository, times(3)).updateDemoValue(codeCaptor.capture(), valueCaptor.capture());
        assertEquals(Set.of("PAGE_EXPOSE", "PAGE_VIEW", "VISITOR_UV"), Set.copyOf(codeCaptor.getAllValues()));
        verify(repository, never()).updateDemoValue(eqCode("ADD_CART"), anyLong());
        verify(repository, never()).updateDemoValue(eqCode("SETTLE"), anyLong());
        verify(repository, never()).updateDemoValue(eqCode("BUYER_COUNT"), anyLong());
        assertTrue(hit);
    }

    @Test
    @DisplayName("growTick 抽中含 dataflow 类指标返回 true, 全非 dataflow 类指标返回 false 但仍累加")
    void growTickReturnSemanticsFollowsDataflowPresence() {
        // 全非 dataflow: OVERVIEW + DATASET 指标
        List<StoreDisplayStrategyDTO> rows = List.of(
                strategy(StoreDisplayTypeEnum.BUYER_COUNT, true, 0L, 2),
                strategy(StoreDisplayTypeEnum.NEW_BUYER_COUNT, true, 0L, 3),
                strategy(StoreDisplayTypeEnum.DATASET_MEMBER, true, 0L, 1));
        when(repository.getPace()).thenReturn(pace(5, 2));
        when(repository.listStrategies()).thenReturn(rows);

        boolean miss = domain.growTick();
        assertFalse(miss);
        verify(repository, times(2)).updateDemoValue(anyString(), anyLong());

        // 含 dataflow 类指标(直接 target=DATAFLOW)
        List<StoreDisplayStrategyDTO> dataflowRows = List.of(
                strategy(StoreDisplayTypeEnum.PAGE_EXPOSE, true, 0L, 2),
                strategy(StoreDisplayTypeEnum.BUYER_COUNT, true, 0L, 3));
        when(repository.listStrategies()).thenReturn(dataflowRows);
        boolean hit = domain.growTick();
        assertTrue(hit);
    }

    @Test
    @DisplayName("growTick 抽中 ONCHAIN 双落点指标(applyToDataflowToo=true)也返回 true")
    void growTickTreatsOnchainDualTargetAsDataflowHit() {
        List<StoreDisplayStrategyDTO> rows = List.of(
                strategy(StoreDisplayTypeEnum.TRADE_NODES, true, 0L, 2));
        when(repository.getPace()).thenReturn(pace(5, 1));
        when(repository.listStrategies()).thenReturn(rows);

        assertTrue(domain.growTick());
        verify(repository, times(1)).updateDemoValue("TRADE_NODES", 2L);
    }

    @Test
    @DisplayName("growTick 无候选(全停用/增长非正)返回 false 且不落库")
    void growTickReturnsFalseWithoutCandidates() {
        List<StoreDisplayStrategyDTO> rows = List.of(
                strategy(StoreDisplayTypeEnum.PAGE_EXPOSE, false, 10L, 1),
                strategy(StoreDisplayTypeEnum.PAGE_VIEW, true, 20L, 0));
        when(repository.getPace()).thenReturn(pace(5, 3));
        when(repository.listStrategies()).thenReturn(rows);

        assertFalse(domain.growTick());
        verify(repository, never()).updateDemoValue(anyString(), anyLong());
    }

    @Test
    @DisplayName("growTick 节奏未配置(randomCount 空/非正)返回 false 且不落库")
    void growTickReturnsFalseWhenPaceNotConfigured() {
        when(repository.getPace()).thenReturn(pace(5, 0));
        assertFalse(domain.growTick());

        when(repository.getPace()).thenReturn(pace(5, null));
        assertFalse(domain.growTick());

        when(repository.getPace()).thenReturn(null);
        assertFalse(domain.growTick());

        verify(repository, never()).listStrategies();
        verify(repository, never()).updateDemoValue(anyString(), anyLong());
    }

    // ==================== isSelectedStore / 选中门店 ====================

    @Test
    @DisplayName("isSelectedStore 命中缓存直接判定, 不回源查库")
    void isSelectedStoreHitsCacheWithoutDbQuery() {
        when(repository.getSelectedStoreCache()).thenReturn(Set.of(10L, 20L));

        assertTrue(domain.isSelectedStore(10L));
        assertFalse(domain.isSelectedStore(30L));
        verify(repository, never()).listStores();
    }

    @Test
    @DisplayName("isSelectedStore 缓存 miss 查库回填后判定")
    void isSelectedStoreBackfillsCacheOnMiss() {
        when(repository.getSelectedStoreCache()).thenReturn(null, Set.of(10L, 20L));
        when(repository.listStores()).thenReturn(List.of(store(10L, "门店A"), store(20L, "门店B")));

        assertTrue(domain.isSelectedStore(10L));
        verify(repository).saveSelectedStoreCache(Set.of(10L, 20L));
        // 回填后命中缓存, 不再回源
        assertFalse(domain.isSelectedStore(99L));
        verify(repository, times(1)).listStores();
        verify(repository, times(1)).saveSelectedStoreCache(any());
    }

    @Test
    @DisplayName("removeStore 删除后驱逐缓存, 下次判定回源不再命中")
    void removeStoreEvictsCacheAndStoreStaysUnselected() {
        when(repository.getSelectedStoreCache()).thenReturn(null);
        when(repository.listStores()).thenReturn(List.of());

        domain.removeStore(7L);

        verify(repository).deleteStore(7L);
        verify(repository).deleteSelectedStoreCache();
        assertFalse(domain.isSelectedStore(7L));
    }

    @Test
    @DisplayName("addStore 落库并驱逐缓存")
    void addStoreInsertsAndEvictsCache() {
        StoreDisplayStoreDTO dto = store(8L, "门店C");

        domain.addStore(dto);

        verify(repository).insertStore(dto);
        verify(repository).deleteSelectedStoreCache();
    }

    @Test
    @DisplayName("isSelectedStore 入参 null 返回 false")
    void isSelectedStoreReturnsFalseForNull() {
        assertFalse(domain.isSelectedStore(null));
        verifyNoInteractions(repository);
    }

    // ==================== listStrategiesWithDefault / save / displayValue ====================

    @Test
    @DisplayName("listStrategiesWithDefault 按枚举声明序补默认行, 已配置行原样保留")
    void listStrategiesWithDefaultFillsMissingRowsByEnumOrder() {
        StoreDisplayStrategyDTO configured = StoreDisplayStrategyDTO.builder()
                .typeCode(StoreDisplayTypeEnum.PAGE_EXPOSE)
                .typeName("页面曝光自定义")
                .enabled(true)
                .demoValue(100L)
                .growthValue(5)
                .sort(3)
                .build();
        when(repository.listStrategies()).thenReturn(List.of(configured));

        List<StoreDisplayStrategyDTO> result = domain.listStrategiesWithDefault();

        assertEquals(StoreDisplayTypeEnum.values().length, result.size());
        for (int i = 0; i < result.size(); i++) {
            assertEquals(StoreDisplayTypeEnum.values()[i], result.get(i).getTypeCode());
        }
        // 已配置行原样保留
        StoreDisplayStrategyDTO first = result.get(0);
        assertEquals("页面曝光自定义", first.getTypeName());
        assertTrue(first.getEnabled());
        assertEquals(100L, first.getDemoValue());
        assertEquals(5, first.getGrowthValue());
        assertEquals(3, first.getSort());
        // 缺行补默认(停用/演示 0/增长 0/排序 ordinal/名称取枚举描述)
        StoreDisplayStrategyDTO second = result.get(1);
        assertEquals(StoreDisplayTypeEnum.PAGE_VIEW, second.getTypeCode());
        assertFalse(second.getEnabled());
        assertEquals(0L, second.getDemoValue());
        assertEquals(0, second.getGrowthValue());
        assertEquals(StoreDisplayTypeEnum.PAGE_VIEW.ordinal(), second.getSort());
        assertEquals(StoreDisplayTypeEnum.PAGE_VIEW.getDesc(), second.getTypeName());
    }

    @Test
    @DisplayName("saveStrategies 逐行 upsert")
    void saveStrategiesUpsertsRowByRow() {
        List<StoreDisplayStrategyDTO> rows = List.of(
                strategy(StoreDisplayTypeEnum.PAGE_EXPOSE, true, 10L, 1),
                strategy(StoreDisplayTypeEnum.PAGE_VIEW, false, 20L, 2));

        domain.saveStrategies(rows);

        verify(repository).upsertStrategy(rows.get(0));
        verify(repository).upsertStrategy(rows.get(1));
    }

    @Test
    @DisplayName("saveStrategies 空列表直接返回, 不触仓储")
    void saveStrategiesSkipsEmptyList() {
        domain.saveStrategies(List.of());
        verify(repository, never()).upsertStrategy(any());
    }

    @Test
    @DisplayName("savePace 透传仓储 upsertPace")
    void savePaceDelegatesToRepository() {
        StoreDisplayPaceDTO dto = pace(10, 4);
        domain.savePace(dto);
        verify(repository).upsertPace(dto);
    }

    @Test
    @DisplayName("getPace 透传仓储节奏配置")
    void getPaceDelegatesToRepository() {
        StoreDisplayPaceDTO dto = pace(3, 3);
        when(repository.getPace()).thenReturn(dto);
        assertEquals(dto, domain.getPace());
    }

    @Test
    @DisplayName("displayValue 取指标演示累计值, 缺行 0 兜底")
    void displayValueReadsDemoValueWithZeroFallback() {
        when(repository.listStrategies()).thenReturn(List.of(
                strategy(StoreDisplayTypeEnum.PAGE_EXPOSE, true, 100L, 5)));

        assertEquals(100L, domain.displayValue("PAGE_EXPOSE"));
        assertEquals(0L, domain.displayValue("PAGE_VIEW"));
        assertEquals(0L, domain.displayValue("NOT_EXIST"));
        assertEquals(0L, domain.displayValue(null));
    }

    // ==================== overlay 家族 ====================

    @Test
    @DisplayName("overlayDataflow 真实值(null 按 0) + 演示值, 双落点上链指标也叠加")
    void overlayDataflowAddsDemoOverRealWithZeroFallback() {
        when(repository.listStrategies()).thenReturn(List.of(
                strategy(StoreDisplayTypeEnum.PAGE_EXPOSE, true, 5L, 1),
                strategy(StoreDisplayTypeEnum.ADD_CART, true, 7L, 1),
                strategy(StoreDisplayTypeEnum.TRADE_NODES, true, 100L, 1),
                strategy(StoreDisplayTypeEnum.TRUSTED_EVIDENCE, true, 50L, 1)));
        StoreDataflowRes real = new StoreDataflowRes();
        real.setPageExpose(10L);
        real.setAddToCart(null);
        real.setTradeNodes(20L);
        real.setTrustedEvidence(null);
        StoreDataflowRes snapshot = TransferUtils.transfer(real, StoreDataflowRes::new);

        StoreDataflowRes res = domain.overlayDataflow(real);

        assertEquals(15L, res.getPageExpose());
        assertEquals(7L, res.getAddToCart());
        assertEquals(120L, res.getTradeNodes());
        assertEquals(50L, res.getTrustedEvidence());
        // 无演示配置的指标保持真实值
        assertEquals(0L, res.getPageView());
        assertEquals(6L, res.getDataDomains());
        assertDataflowUnchanged(real, snapshot);
    }

    @Test
    @DisplayName("overlayDataflow 不修改传入 real 对象的任何字段")
    void overlayDataflowNeverMutatesInput() {
        when(repository.listStrategies()).thenReturn(List.of(
                strategy(StoreDisplayTypeEnum.PAGE_EXPOSE, true, 999L, 1)));
        StoreDataflowRes real = new StoreDataflowRes();
        real.setPageExpose(10L);
        real.setGoodsVisit(3L);
        StoreDataflowRes snapshot = TransferUtils.transfer(real, StoreDataflowRes::new);

        domain.overlayDataflow(real);

        assertDataflowUnchanged(real, snapshot);
    }

    @Test
    @DisplayName("overlayOnchain 两字段同值叠加(与数据流同一份演示值), 核验通过率不动")
    void overlayOnchainAddsSameDemoToBothFields() {
        when(repository.listStrategies()).thenReturn(List.of(
                strategy(StoreDisplayTypeEnum.TRADE_NODES, true, 100L, 1),
                strategy(StoreDisplayTypeEnum.TRUSTED_EVIDENCE, true, 50L, 1)));
        StoreOnchainSummaryRes real = new StoreOnchainSummaryRes();
        real.setTradeNodes(10L);
        real.setTrustedEvidence(null);
        real.setVerifyPassRate(new BigDecimal("88.80"));

        StoreOnchainSummaryRes res = domain.overlayOnchain(real);

        assertEquals(110L, res.getTradeNodes());
        assertEquals(50L, res.getTrustedEvidence());
        assertEquals(new BigDecimal("88.80"), res.getVerifyPassRate());
        // 传入 real 不变
        assertEquals(10L, real.getTradeNodes());
        assertNull(real.getTrustedEvidence());
        assertEquals(new BigDecimal("88.80"), real.getVerifyPassRate());
    }

    @Test
    @DisplayName("overlayOverview 只叠 current, previous 保持上期真实不动")
    void overlayOverviewOverlaysCurrentOnlyAndKeepsPrevious() {
        when(repository.listStrategies()).thenReturn(List.of(
                strategy(StoreDisplayTypeEnum.BUYER_COUNT, true, 5L, 1),
                strategy(StoreDisplayTypeEnum.PAY_AMOUNT, true, 2000L, 1)));
        StoreHomeOverviewRes real = new StoreHomeOverviewRes();
        real.getCurrent().setBuyerCount(3);
        real.getCurrent().setPayAmount(Money.of(100L));
        real.getPrevious().setBuyerCount(7);
        real.getPrevious().setPayAmount(Money.of(500L));

        StoreHomeOverviewRes res = domain.overlayOverview(real);

        // current 叠加
        assertEquals(8, res.getCurrent().getBuyerCount());
        assertEquals(2100L, res.getCurrent().getPayAmount().getCent());
        // previous 不叠加
        assertEquals(7, res.getPrevious().getBuyerCount());
        assertEquals(500L, res.getPrevious().getPayAmount().getCent());
        // 传入 real 不变
        assertEquals(3, real.getCurrent().getBuyerCount());
        assertEquals(100L, real.getCurrent().getPayAmount().getCent());
        assertEquals(7, real.getPrevious().getBuyerCount());
        assertEquals(500L, real.getPrevious().getPayAmount().getCent());
    }

    @Test
    @DisplayName("overlayOverview 不修改传入 real 对象的任何字段(含嵌套两期指标)")
    void overlayOverviewNeverMutatesInput() {
        when(repository.listStrategies()).thenReturn(List.of(
                strategy(StoreDisplayTypeEnum.BUYER_COUNT, true, 5L, 1),
                strategy(StoreDisplayTypeEnum.REFUND_AMOUNT, true, 500L, 1),
                strategy(StoreDisplayTypeEnum.REPURCHASE_RATE, true, 10L, 1)));
        StoreHomeOverviewRes real = new StoreHomeOverviewRes();
        real.getCurrent().setBuyerCount(3);
        real.getCurrent().setPayAmount(Money.of(100L));
        real.getCurrent().setRefundAmount(Money.of(30L));
        real.getCurrent().setRepurchaseRate(new BigDecimal("1.5"));
        real.getPrevious().setBuyerCount(7);
        StoreHomeOverviewRes.TradeMetrics snapshotCurrent = TransferUtils.transfer(real.getCurrent(), StoreHomeOverviewRes.TradeMetrics::new);
        StoreHomeOverviewRes.TradeMetrics snapshotPrevious = TransferUtils.transfer(real.getPrevious(), StoreHomeOverviewRes.TradeMetrics::new);

        domain.overlayOverview(real);

        assertMetricsUnchanged(real.getCurrent(), snapshotCurrent);
        assertMetricsUnchanged(real.getPrevious(), snapshotPrevious);
    }

    @Test
    @DisplayName("overlayDatasetSummary 按 datasetType 匹配 DATASET_* 指标叠 total, 无匹配行保持不变")
    void overlayDatasetSummaryMatchesByDatasetType() {
        when(repository.listStrategies()).thenReturn(List.of(
                strategy(StoreDisplayTypeEnum.DATASET_MEMBER, true, 11L, 1),
                strategy(StoreDisplayTypeEnum.DATASET_ORDER, true, 22L, 1)));
        DatasetSummaryRes member = new DatasetSummaryRes();
        member.setDatasetType(DatasetTypeEnum.MEMBER);
        member.setDatasetName("会员数据集");
        member.setTotal(100L);
        member.setPercent(new BigDecimal("16.67"));
        DatasetSummaryRes order = new DatasetSummaryRes();
        order.setDatasetType(DatasetTypeEnum.ORDER);
        order.setTotal(null);
        DatasetSummaryRes goods = new DatasetSummaryRes();
        goods.setDatasetType(DatasetTypeEnum.GOODS);
        goods.setTotal(50L);
        List<DatasetSummaryRes> real = List.of(member, order, goods);

        List<DatasetSummaryRes> res = domain.overlayDatasetSummary(real);

        assertEquals(3, res.size());
        assertEquals(111L, res.get(0).getTotal());
        assertEquals(new BigDecimal("16.67"), res.get(0).getPercent());
        assertEquals(22L, res.get(1).getTotal());
        assertEquals(50L, res.get(2).getTotal());
        // 传入 real 各行不变
        assertEquals(100L, real.get(0).getTotal());
        assertNull(real.get(1).getTotal());
        assertEquals(50L, real.get(2).getTotal());
    }

    @Test
    @DisplayName("overlay 家族入参 null 返回 null")
    void overlayFamilyReturnsNullForNullInput() {
        assertNull(domain.overlayDataflow(null));
        assertNull(domain.overlayOnchain(null));
        assertNull(domain.overlayOverview(null));
        assertNull(domain.overlayDatasetSummary(null));
    }

    @Test
    @DisplayName("overlayOnchain 未配置演示值时输出与真实一致")
    void overlayOnchainKeepsRealWithoutDemoConfig() {
        when(repository.listStrategies()).thenReturn(List.of());
        StoreOnchainSummaryRes real = StoreOnchainSummaryRes.empty();

        StoreOnchainSummaryRes res = domain.overlayOnchain(real);

        assertEquals(0L, res.getTradeNodes());
        assertEquals(0L, res.getTrustedEvidence());
    }

    /**
     * 断言数据流出参与深拷贝快照逐字段一致(overlay 未改写入参)
     *
     * @param real     传入 real 对象
     * @param snapshot 调用前快照
     */
    private void assertDataflowUnchanged(StoreDataflowRes real, StoreDataflowRes snapshot) {
        assertEquals(snapshot.getPageExpose(), real.getPageExpose());
        assertEquals(snapshot.getPageView(), real.getPageView());
        assertEquals(snapshot.getGoodsVisit(), real.getGoodsVisit());
        assertEquals(snapshot.getVisitorCount(), real.getVisitorCount());
        assertEquals(snapshot.getAddToCart(), real.getAddToCart());
        assertEquals(snapshot.getGoodsCollect(), real.getGoodsCollect());
        assertEquals(snapshot.getOrderPayCount(), real.getOrderPayCount());
        assertEquals(snapshot.getDeliverCount(), real.getDeliverCount());
        assertEquals(snapshot.getSignedCount(), real.getSignedCount());
        assertEquals(snapshot.getSettleCount(), real.getSettleCount());
        assertEquals(snapshot.getVerifyCount(), real.getVerifyCount());
        assertEquals(snapshot.getTradeNodes(), real.getTradeNodes());
        assertEquals(snapshot.getTrustedEvidence(), real.getTrustedEvidence());
        assertEquals(snapshot.getDataDomains(), real.getDataDomains());
    }

    /**
     * 断言经营指标与快照逐字段一致(overlay 未改写入参)
     *
     * @param metrics  传入指标对象
     * @param snapshot 调用前快照
     */
    private void assertMetricsUnchanged(StoreHomeOverviewRes.TradeMetrics metrics, StoreHomeOverviewRes.TradeMetrics snapshot) {
        assertEquals(snapshot.getBuyerCount(), metrics.getBuyerCount());
        assertEquals(snapshot.getNewBuyerCount(), metrics.getNewBuyerCount());
        assertEquals(snapshot.getPayOrderCount(), metrics.getPayOrderCount());
        assertEquals(snapshot.getPayAmount(), metrics.getPayAmount());
        assertEquals(snapshot.getRefundAmount(), metrics.getRefundAmount());
        assertEquals(snapshot.getRefundOrderCount(), metrics.getRefundOrderCount());
        assertEquals(snapshot.getAvgOrderAmount(), metrics.getAvgOrderAmount());
        assertEquals(snapshot.getRepurchaseRate(), metrics.getRepurchaseRate());
    }

    /**
     * 构造按指标编码匹配的 verify 参数(用于 never 校验)
     *
     * @param typeCode 指标编码
     * @return 等值匹配器
     */
    private String eqCode(String typeCode) {
        return org.mockito.ArgumentMatchers.eq(typeCode);
    }
}
