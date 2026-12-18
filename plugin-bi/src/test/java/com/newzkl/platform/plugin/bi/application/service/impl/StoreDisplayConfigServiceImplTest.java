package com.newzkl.platform.plugin.bi.application.service.impl;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.newzkl.platform.base.common.core.model.exception.BusinessException;
import com.newzkl.platform.base.common.core.model.money.Money;
import com.newzkl.platform.plugin.bi.domain.adapt.api.StoreContextApi;
import com.newzkl.platform.plugin.bi.domain.service.DatasetStatDomain;
import com.newzkl.platform.plugin.bi.domain.service.StoreDisplayDomain;
import com.newzkl.platform.plugin.bi.domain.service.StoreStatDomain;
import com.newzkl.platform.plugin.bi.model.dto.StoreBrief;
import com.newzkl.platform.plugin.bi.model.dto.StoreDisplayPaceDTO;
import com.newzkl.platform.plugin.bi.model.dto.StoreDisplayStoreDTO;
import com.newzkl.platform.plugin.bi.model.dto.StoreDisplayStrategyDTO;
import com.newzkl.platform.plugin.bi.model.enums.DatasetTypeEnum;
import com.newzkl.platform.plugin.bi.model.enums.StoreDisplayTypeEnum;
import com.newzkl.platform.plugin.bi.model.query.StoreSelectableQuery;
import com.newzkl.platform.plugin.bi.model.req.store.StoreDisplayConfigSaveReq;
import com.newzkl.platform.plugin.bi.model.req.store.StoreDisplayStoreAddReq;
import com.newzkl.platform.plugin.bi.model.req.store.StoreDisplayStoreRemoveReq;
import com.newzkl.platform.plugin.bi.model.res.channel.DatasetSummaryRes;
import com.newzkl.platform.plugin.bi.model.res.store.StoreDataflowRes;
import com.newzkl.platform.plugin.bi.model.res.store.StoreDisplayConfigRes;
import com.newzkl.platform.plugin.bi.model.res.store.StoreHomeOverviewRes;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.List;
import java.util.Map;
import java.util.function.Function;
import java.util.stream.Collectors;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

/**
 * {@code StoreDisplayConfigServiceImpl} 门店展示配置应用编排测试
 *
 * <p>锁定: 展示数据值 = 真实(选中门店聚合, null 按 0) + 演示(0 兜底); 整包保存校验
 * intervalSeconds≥1 / randomCount≥1 / growthValue≥0; 可选门店分页排除已选; 重复添加门店幂等</p>
 */
@ExtendWith(MockitoExtension.class)
@DisplayName("门店展示配置应用编排")
class StoreDisplayConfigServiceImplTest {

    private static final Long STORE_A = 66L;
    private static final Long STORE_B = 67L;
    private static final Long CHANNEL_A = 700L;

    @Mock
    private StoreDisplayDomain storeDisplayDomain;

    @Mock
    private StoreStatDomain storeStatDomain;

    @Mock
    private DatasetStatDomain datasetStatDomain;

    @Mock
    private StoreContextApi storeContextApi;

    private StoreDisplayConfigServiceImpl service;

    @BeforeEach
    void setUp() {
        service = new StoreDisplayConfigServiceImpl(
                storeDisplayDomain, storeStatDomain, datasetStatDomain, storeContextApi);
    }

    // ==================== 夹具 ====================

    private static StoreDisplayStrategyDTO strategy(StoreDisplayTypeEnum type, Long demoValue, Integer growthValue) {
        return StoreDisplayStrategyDTO.builder()
                .typeCode(type)
                .typeName(type.getDesc())
                .enabled(true)
                .demoValue(demoValue)
                .growthValue(growthValue)
                .sort(type.ordinal())
                .build();
    }

    private static StoreDisplayStoreDTO selectedStore(Long storeId) {
        return StoreDisplayStoreDTO.builder().storeId(storeId).storeName("门店" + storeId).build();
    }

    private static DatasetSummaryRes datasetRow(DatasetTypeEnum type, Long total) {
        DatasetSummaryRes row = new DatasetSummaryRes();
        row.setDatasetType(type);
        row.setDatasetName(type.getValue());
        row.setTotal(total);
        return row;
    }

    // ==================== 配置查询: 展示值合成 ====================

    @Test
    @DisplayName("配置查询: 展示数据值 = 真实 + 演示, 真实缺失按 0")
    void shouldComposeDisplayValueWithRealPlusDemo() {
        when(storeDisplayDomain.listSelectedStores()).thenReturn(List.of(selectedStore(STORE_A)));
        when(storeContextApi.channelId(STORE_A)).thenReturn(CHANNEL_A);
        StoreDataflowRes dataflow = new StoreDataflowRes();
        dataflow.setPageExpose(5L);
        // 商品加购真实链路暂缓恒 null, 真实按 0
        dataflow.setAddToCart(null);
        when(storeStatDomain.dataflow(CHANNEL_A, STORE_A)).thenReturn(dataflow);
        StoreHomeOverviewRes overview = new StoreHomeOverviewRes();
        overview.getCurrent().setBuyerCount(3);
        when(storeStatDomain.overview(STORE_A)).thenReturn(overview);
        when(datasetStatDomain.summary(CHANNEL_A, STORE_A)).thenReturn(
                List.of(datasetRow(DatasetTypeEnum.MEMBER, 40L)));
        when(storeDisplayDomain.listStrategiesWithDefault()).thenReturn(List.of(
                strategy(StoreDisplayTypeEnum.PAGE_EXPOSE, 100L, 2),
                strategy(StoreDisplayTypeEnum.ADD_CART, 7L, 1),
                strategy(StoreDisplayTypeEnum.TRADE_NODES, 11L, 1),
                strategy(StoreDisplayTypeEnum.BUYER_COUNT, 9L, 1),
                strategy(StoreDisplayTypeEnum.DATASET_MEMBER, 6L, 1)));
        StoreDisplayPaceDTO pace = StoreDisplayPaceDTO.builder().intervalSeconds(3).randomCount(3).build();
        when(storeDisplayDomain.getPace()).thenReturn(pace);

        StoreDisplayConfigRes res = service.config();

        Map<StoreDisplayTypeEnum, StoreDisplayConfigRes.ItemRes> items = res.getStrategies().stream()
                .collect(Collectors.toMap(StoreDisplayConfigRes.ItemRes::getTypeCode, Function.identity()));
        assertEquals(105L, items.get(StoreDisplayTypeEnum.PAGE_EXPOSE).getDisplayValue());
        assertEquals(7L, items.get(StoreDisplayTypeEnum.ADD_CART).getDisplayValue());
        // 上链双落点指标真实值同源数据流聚合
        assertEquals(11L, items.get(StoreDisplayTypeEnum.TRADE_NODES).getDisplayValue());
        assertEquals(12L, items.get(StoreDisplayTypeEnum.BUYER_COUNT).getDisplayValue());
        assertEquals(46L, items.get(StoreDisplayTypeEnum.DATASET_MEMBER).getDisplayValue());
        assertEquals(3, res.getPace().getIntervalSeconds());
        assertEquals(3, res.getPace().getRandomCount());
    }

    @Test
    @DisplayName("配置查询: 演示值缺失按 0, 真实值跨选中门店累加")
    void shouldAggregateRealValueAcrossSelectedStores() {
        when(storeDisplayDomain.listSelectedStores()).thenReturn(
                List.of(selectedStore(STORE_A), selectedStore(STORE_B)));
        when(storeContextApi.channelId(STORE_A)).thenReturn(CHANNEL_A);
        when(storeContextApi.channelId(STORE_B)).thenReturn(CHANNEL_A);
        StoreDataflowRes flowA = new StoreDataflowRes();
        flowA.setPageExpose(5L);
        StoreDataflowRes flowB = new StoreDataflowRes();
        flowB.setPageExpose(6L);
        when(storeStatDomain.dataflow(CHANNEL_A, STORE_A)).thenReturn(flowA);
        when(storeStatDomain.dataflow(CHANNEL_A, STORE_B)).thenReturn(flowB);
        when(storeStatDomain.overview(anyLong())).thenReturn(new StoreHomeOverviewRes());
        when(datasetStatDomain.summary(eq(CHANNEL_A), anyLong())).thenReturn(List.of());
        when(storeDisplayDomain.listStrategiesWithDefault()).thenReturn(List.of(
                strategy(StoreDisplayTypeEnum.PAGE_EXPOSE, null, 2)));

        StoreDisplayConfigRes res = service.config();

        assertEquals(11L, res.getStrategies().getFirst().getDisplayValue());
    }

    @Test
    @DisplayName("配置查询: 经营总览金额取分值合成, 数据集各行按类型匹配真实值")
    void shouldReadOverviewMoneyAndDatasetRealValues() {
        when(storeDisplayDomain.listSelectedStores()).thenReturn(List.of(selectedStore(STORE_A)));
        when(storeContextApi.channelId(STORE_A)).thenReturn(CHANNEL_A);
        when(storeStatDomain.dataflow(anyLong(), anyLong())).thenReturn(new StoreDataflowRes());
        StoreHomeOverviewRes overview = new StoreHomeOverviewRes();
        overview.getCurrent().setPayAmount(Money.of(2000L));
        overview.getCurrent().setPayOrderCount(8);
        when(storeStatDomain.overview(STORE_A)).thenReturn(overview);
        when(datasetStatDomain.summary(CHANNEL_A, STORE_A)).thenReturn(List.of(
                datasetRow(DatasetTypeEnum.MEMBER, 40L),
                datasetRow(DatasetTypeEnum.GOODS, 55L)));
        when(storeDisplayDomain.listStrategiesWithDefault()).thenReturn(List.of(
                strategy(StoreDisplayTypeEnum.PAY_AMOUNT, 100L, 2),
                strategy(StoreDisplayTypeEnum.PAY_ORDER_COUNT, 4L, 1),
                strategy(StoreDisplayTypeEnum.DATASET_GOODS, 5L, 1)));
        when(storeDisplayDomain.getPace()).thenReturn(null);

        StoreDisplayConfigRes res = service.config();

        Map<StoreDisplayTypeEnum, StoreDisplayConfigRes.ItemRes> items = res.getStrategies().stream()
                .collect(Collectors.toMap(StoreDisplayConfigRes.ItemRes::getTypeCode, Function.identity()));
        assertEquals(2100L, items.get(StoreDisplayTypeEnum.PAY_AMOUNT).getDisplayValue());
        assertEquals(12L, items.get(StoreDisplayTypeEnum.PAY_ORDER_COUNT).getDisplayValue());
        assertEquals(60L, items.get(StoreDisplayTypeEnum.DATASET_GOODS).getDisplayValue());
    }

    @Test
    @DisplayName("配置查询: 无选中门店时真实值为 0, 展示值即演示值")
    void shouldReturnDemoOnlyWhenNoSelectedStore() {
        when(storeDisplayDomain.listSelectedStores()).thenReturn(List.of());
        when(storeDisplayDomain.listStrategiesWithDefault()).thenReturn(List.of(
                strategy(StoreDisplayTypeEnum.PAGE_EXPOSE, 100L, 2)));
        when(storeDisplayDomain.getPace()).thenReturn(StoreDisplayPaceDTO.builder().intervalSeconds(3).randomCount(3).build());

        StoreDisplayConfigRes res = service.config();

        assertEquals(100L, res.getStrategies().getFirst().getDisplayValue());
        verifyNoInteractions(storeStatDomain, datasetStatDomain, storeContextApi);
    }

    // ==================== 配置保存: 校验 + 落库 ====================

    @Test
    @DisplayName("保存校验: 触发间隔秒数小于 1 抛业务异常")
    void shouldRejectIntervalSecondsBelowOne() {
        StoreDisplayConfigSaveReq req = validSaveReq();
        req.getPace().setIntervalSeconds(0);

        assertThrows(BusinessException.class, () -> service.saveConfig(req));
        verify(storeDisplayDomain, never()).saveStrategies(any());
        verify(storeDisplayDomain, never()).savePace(any());
    }

    @Test
    @DisplayName("保存校验: 随机累加个数小于 1 抛业务异常")
    void shouldRejectRandomCountBelowOne() {
        StoreDisplayConfigSaveReq req = validSaveReq();
        req.getPace().setRandomCount(0);

        assertThrows(BusinessException.class, () -> service.saveConfig(req));
        verify(storeDisplayDomain, never()).saveStrategies(any());
    }

    @Test
    @DisplayName("保存校验: 单次增长值为负抛业务异常")
    void shouldRejectNegativeGrowthValue() {
        StoreDisplayConfigSaveReq req = validSaveReq();
        req.getStrategies().getFirst().setGrowthValue(-1);

        assertThrows(BusinessException.class, () -> service.saveConfig(req));
        verify(storeDisplayDomain, never()).saveStrategies(any());
        verify(storeDisplayDomain, never()).savePace(any());
    }

    @Test
    @DisplayName("整包保存: 策略与节奏各自落库, 保存后不触发推送")
    void shouldSaveStrategiesAndPaceWithoutPush() {
        StoreDisplayConfigSaveReq req = validSaveReq();

        service.saveConfig(req);

        ArgumentCaptor<List<StoreDisplayStrategyDTO>> strategiesCaptor = ArgumentCaptor.captor();
        verify(storeDisplayDomain).saveStrategies(strategiesCaptor.capture());
        StoreDisplayStrategyDTO saved = strategiesCaptor.getValue().getFirst();
        assertEquals(StoreDisplayTypeEnum.PAGE_EXPOSE, saved.getTypeCode());
        assertEquals(StoreDisplayTypeEnum.PAGE_EXPOSE.getDesc(), saved.getTypeName());
        assertEquals(Boolean.TRUE, saved.getEnabled());
        assertEquals(100L, saved.getDemoValue());
        assertEquals(2, saved.getGrowthValue());
        assertEquals(StoreDisplayTypeEnum.PAGE_EXPOSE.ordinal(), saved.getSort());
        verify(storeDisplayDomain).savePace(StoreDisplayPaceDTO.builder().intervalSeconds(3).randomCount(2).build());
    }

    // ==================== 门店选择 ====================

    @Test
    @DisplayName("可选门店分页: 排除已选门店")
    void shouldExcludeSelectedStoresFromSelectablePage() {
        StoreSelectableQuery query = new StoreSelectableQuery();
        query.setName("门店");
        query.setPageNum(1L);
        query.setPageSize(10L);
        Page<StoreBrief> page = new Page<>(1, 10, 3);
        page.setRecords(List.of(
                StoreBrief.builder().storeId(STORE_A).storeName("门店A").build(),
                StoreBrief.builder().storeId(STORE_B).storeName("门店B").build(),
                StoreBrief.builder().storeId(68L).storeName("门店C").build()));
        when(storeContextApi.pageStores("门店", 1L, 10L)).thenReturn(page);
        when(storeDisplayDomain.listSelectedStores()).thenReturn(List.of(selectedStore(STORE_A)));

        Page<StoreDisplayStoreDTO> res = service.selectableStores(query);

        assertEquals(3, res.getTotal());
        assertEquals(List.of(STORE_B, 68L),
                res.getRecords().stream().map(StoreDisplayStoreDTO::getStoreId).toList());
    }

    @Test
    @DisplayName("添加选中门店: 重复添加幂等不落库")
    void shouldSkipDuplicateAddStore() {
        StoreDisplayStoreAddReq req = new StoreDisplayStoreAddReq();
        req.setStoreId(STORE_A);
        req.setStoreName("门店A");
        when(storeDisplayDomain.listSelectedStores()).thenReturn(List.of(selectedStore(STORE_A)));

        service.addStore(req);

        verify(storeDisplayDomain, never()).addStore(any());
    }

    @Test
    @DisplayName("添加选中门店: 未选门店正常落库并携带名称快照")
    void shouldAddStoreWithNameSnapshot() {
        StoreDisplayStoreAddReq req = new StoreDisplayStoreAddReq();
        req.setStoreId(STORE_B);
        req.setStoreName("门店B");
        when(storeDisplayDomain.listSelectedStores()).thenReturn(List.of(selectedStore(STORE_A)));

        service.addStore(req);

        verify(storeDisplayDomain).addStore(StoreDisplayStoreDTO.builder().storeId(STORE_B).storeName("门店B").build());
    }

    @Test
    @DisplayName("移除选中门店: 透传领域删除")
    void shouldRemoveSelectedStore() {
        StoreDisplayStoreRemoveReq req = new StoreDisplayStoreRemoveReq();
        req.setStoreId(STORE_A);

        service.removeStore(req);

        verify(storeDisplayDomain).removeStore(STORE_A);
    }

    @Test
    @DisplayName("已选门店列表: 透传领域查询")
    void shouldListSelectedStores() {
        when(storeDisplayDomain.listSelectedStores()).thenReturn(List.of(selectedStore(STORE_A)));

        List<StoreDisplayStoreDTO> stores = service.listSelectedStores();

        assertEquals(1, stores.size());
        assertEquals(STORE_A, stores.getFirst().getStoreId());
        assertTrue(stores.getFirst().getStoreName().contains("66"));
    }

    // ==================== 夹具辅助 ====================

    /**
     * 合法整包保存请求 (1 条策略 + 节奏 3 秒抽 2 个)
     *
     * @return 校验通过的保存请求
     */
    private static StoreDisplayConfigSaveReq validSaveReq() {
        StoreDisplayConfigSaveReq req = new StoreDisplayConfigSaveReq();
        StoreDisplayConfigSaveReq.StrategyUpdate item = new StoreDisplayConfigSaveReq.StrategyUpdate();
        item.setTypeCode(StoreDisplayTypeEnum.PAGE_EXPOSE);
        item.setEnabled(Boolean.TRUE);
        item.setDemoValue(100L);
        item.setGrowthValue(2);
        req.setStrategies(List.of(item));
        StoreDisplayConfigSaveReq.PaceUpdate pace = new StoreDisplayConfigSaveReq.PaceUpdate();
        pace.setIntervalSeconds(3);
        pace.setRandomCount(2);
        req.setPace(pace);
        return req;
    }
}
