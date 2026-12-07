package com.newzkl.platform.plugin.appmarket.domain.service.impl;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.newzkl.platform.base.biz.finance.domain.cci.service.CciIncomeDomain;
import com.newzkl.platform.base.biz.finance.model.cci.req.CciIncomePreviewReq;
import com.newzkl.platform.base.biz.finance.model.cci.res.CciIncomePreviewRes;
import com.newzkl.platform.base.common.core.model.constants.TokenConstants;
import com.newzkl.platform.base.common.core.model.enums.CommonEnum;
import com.newzkl.platform.base.common.core.model.exception.BaseErrorCode;
import com.newzkl.platform.base.common.core.model.exception.BusinessException;
import com.newzkl.platform.base.common.core.model.money.Money;
import com.newzkl.platform.base.common.core.utils.spring.SecurityContextHolder;
import com.newzkl.platform.base.common.ddd.facade.StoreGoodsDetailRpcVO;
import com.newzkl.platform.base.common.ddd.model.enums.market.FissionEnum;
import com.newzkl.platform.plugin.appmarket.domain.adapt.api.AppMarketStoreGoodsApi;
import com.newzkl.platform.plugin.appmarket.domain.adapt.repository.AppMarketAppGoodsRepository;
import com.newzkl.platform.plugin.appmarket.domain.adapt.repository.AppMarketAppOrderRepository;
import com.newzkl.platform.plugin.appmarket.domain.adapt.repository.AppMarketAppRepository;
import com.newzkl.platform.plugin.appmarket.model.dto.AppMarketAppDTO;
import com.newzkl.platform.plugin.appmarket.model.dto.AppMarketAppDetailConfig;
import com.newzkl.platform.plugin.appmarket.model.dto.AppMarketAppGoodsDTO;
import com.newzkl.platform.plugin.appmarket.model.dto.AppMarketAppOrderDTO;
import com.newzkl.platform.plugin.appmarket.model.dto.AppMarketAppOrderItemDTO;
import com.newzkl.platform.plugin.appmarket.model.dto.AppMarketGoodsCardItemDTO;
import com.newzkl.platform.plugin.appmarket.model.dto.AppMarketRewardScopeConfig;
import com.newzkl.platform.plugin.appmarket.model.dto.AppMarketRoleReward;
import com.newzkl.platform.plugin.appmarket.model.enums.AppMarketEnum;
import com.newzkl.platform.plugin.appmarket.model.query.AppMarketGoodsSelectQuery;
import com.newzkl.platform.plugin.appmarket.model.res.AppMarketGoodsCardRes;
import com.newzkl.platform.plugin.appmarket.model.res.AppMarketGoodsSelectRes;
import com.newzkl.platform.plugin.appmarket.model.support.AppMarketOrderBizSource;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

/**
 * 应用市场商品选品与商品卡领域测试
 *
 * <p>覆盖选品按应用 × 商品出行与筛选、铺货行失效剔除、分页, 以及商品卡按应用上下文查询、
 * 应用活动级已购切换、只读换算角标与下单上下文下发</p>
 *
 * @author noah
 */
@ExtendWith(MockitoExtension.class)
@DisplayName("应用市场商品选品与商品卡")
class AppMarketGoodsDomainTest {

    @Mock
    private AppMarketAppRepository appMarketAppRepository;

    @Mock
    private AppMarketAppGoodsRepository appMarketAppGoodsRepository;

    @Mock
    private AppMarketStoreGoodsApi appMarketStoreGoodsApi;

    @Mock
    private AppMarketAppOrderRepository appMarketAppOrderRepository;

    @Mock
    private CciIncomeDomain cciIncomeDomain;

    @InjectMocks
    private AppMarketGoodsDomainImpl appMarketGoodsDomain;

    @AfterEach
    void clearSecurityContext() {
        SecurityContextHolder.remove();
    }

    private AppMarketAppDTO app(Long id, AppMarketEnum.AppType appType, String name) {
        AppMarketAppDTO app = new AppMarketAppDTO();
        app.setId(id);
        app.setAppType(appType);
        app.setName(name);
        app.setStatus(CommonEnum.YesOrNo.YES);
        app.setEffectiveTime(LocalDateTime.now().minusDays(1));
        return app;
    }

    private AppMarketAppGoodsDTO appGoods(Long id, Long appId, Long goodsId) {
        AppMarketAppGoodsDTO row = new AppMarketAppGoodsDTO();
        row.setAppId(appId);
        row.setGoodsId(goodsId);
        return row;
    }

    private StoreGoodsDetailRpcVO vo(Long goodsId, String spuName) {
        StoreGoodsDetailRpcVO vo = new StoreGoodsDetailRpcVO();
        vo.setGoodsId(goodsId);
        vo.setSpuId(goodsId + 1000);
        vo.setSpuName(spuName);
        vo.setSellPrice(Money.of("99.00"));
        return vo;
    }

    private AppMarketGoodsSelectQuery selectQuery(int pageNo, int pageSize) {
        AppMarketGoodsSelectQuery query = new AppMarketGoodsSelectQuery();
        query.setPageNo(pageNo);
        query.setPageSize(pageSize);
        return query;
    }

    @Test
    @DisplayName("选品: 同一商品多应用各出一行")
    void select_sameGoodsMultipleApps_shouldReturnRowPerApp() {
        AppMarketAppDTO app1 = app(1L, AppMarketEnum.AppType.PARTNER_ORDER, "合伙人一期");
        AppMarketAppDTO app2 = app(2L, AppMarketEnum.AppType.PARTNER_ORDER, "合伙人二期");
        when(appMarketAppRepository.listEffectiveApps(null, null))
                .thenReturn(List.of(app1, app2));
        when(appMarketAppGoodsRepository.listByAppIds(List.of(1L, 2L), 2000)).thenReturn(List.of(
                appGoods(11L, 1L, 100L),
                appGoods(12L, 2L, 100L),
                appGoods(13L, 1L, 101L)));
        when(appMarketStoreGoodsApi.listDetailByGoodsIds(List.of(100L, 101L)))
                .thenReturn(List.of(vo(100L, "商品A"), vo(101L, "商品B")));

        Page<AppMarketGoodsSelectRes> page = appMarketGoodsDomain.select(selectQuery(1, 10));

        assertEquals(3, page.getRecords().size());
        assertEquals(100L, page.getRecords().get(0).getGoodsId());
        assertEquals(1L, page.getRecords().get(0).getAppId());
        assertEquals("合伙人一期", page.getRecords().get(0).getAppName());
        assertEquals(100L, page.getRecords().get(1).getGoodsId());
        assertEquals(2L, page.getRecords().get(1).getAppId());
        assertEquals(101L, page.getRecords().get(2).getGoodsId());
        assertEquals("商品A", page.getRecords().get(0).getSpuName());
    }

    @Test
    @DisplayName("选品: appType、appId 与名称按 AND 过滤")
    void select_shouldApplyFilters() {
        AppMarketGoodsSelectQuery query = selectQuery(1, 10);
        query.setAppType(AppMarketEnum.AppType.PARTNER_ORDER);
        query.setAppId(1L);
        query.setName("苹果");
        when(appMarketAppRepository.listEffectiveApps(AppMarketEnum.AppType.PARTNER_ORDER, 1L))
                .thenReturn(List.of(app(1L, AppMarketEnum.AppType.PARTNER_ORDER, "合伙人一期")));
        when(appMarketAppGoodsRepository.listByAppIds(List.of(1L), 2000)).thenReturn(List.of(
                appGoods(11L, 1L, 100L), appGoods(12L, 1L, 101L)));
        when(appMarketStoreGoodsApi.listDetailByGoodsIds(List.of(100L, 101L)))
                .thenReturn(List.of(vo(100L, "苹果手机"), vo(101L, "香蕉手机")));

        Page<AppMarketGoodsSelectRes> page = appMarketGoodsDomain.select(query);

        assertEquals(1, page.getRecords().size());
        assertEquals(100L, page.getRecords().get(0).getGoodsId());
        verify(appMarketAppRepository).listEffectiveApps(AppMarketEnum.AppType.PARTNER_ORDER, 1L);
    }

    @Test
    @DisplayName("选品: 无启用应用或应用无商品返回空页")
    void select_noAppsOrNoGoods_shouldReturnEmptyPage() {
        when(appMarketAppRepository.listEffectiveApps(null, null))
                .thenReturn(List.of());
        assertTrue(appMarketGoodsDomain.select(selectQuery(1, 10)).getRecords().isEmpty());

        when(appMarketAppRepository.listEffectiveApps(null, null))
                .thenReturn(List.of(app(1L, AppMarketEnum.AppType.PARTNER_ORDER, "合伙人一期")));
        when(appMarketAppGoodsRepository.listByAppIds(List.of(1L), 2000)).thenReturn(List.of());
        Page<AppMarketGoodsSelectRes> page = appMarketGoodsDomain.select(selectQuery(1, 10));
        assertTrue(page.getRecords().isEmpty());
        assertNull(page.getRecords().isEmpty() ? null : page.getRecords().get(0));
        verifyNoInteractions(appMarketStoreGoodsApi);
    }

    @Test
    @DisplayName("选品: 铺货行失效剔除且不报错")
    void select_missingStoreGoodsRow_shouldDropRow() {
        when(appMarketAppRepository.listEffectiveApps(null, null))
                .thenReturn(List.of(app(1L, AppMarketEnum.AppType.PARTNER_ORDER, "合伙人一期")));
        when(appMarketAppGoodsRepository.listByAppIds(List.of(1L), 2000)).thenReturn(List.of(
                appGoods(11L, 1L, 100L), appGoods(12L, 1L, 101L)));
        when(appMarketStoreGoodsApi.listDetailByGoodsIds(List.of(100L, 101L)))
                .thenReturn(List.of(vo(100L, "商品A")));

        Page<AppMarketGoodsSelectRes> page = appMarketGoodsDomain.select(selectQuery(1, 10));

        assertEquals(1, page.getRecords().size());
        assertEquals(100L, page.getRecords().get(0).getGoodsId());
    }

    @Test
    @DisplayName("选品: 内存分页与总条数")
    void select_shouldPageInMemory() {
        when(appMarketAppRepository.listEffectiveApps(null, null))
                .thenReturn(List.of(app(1L, AppMarketEnum.AppType.PARTNER_ORDER, "合伙人一期")));
        when(appMarketAppGoodsRepository.listByAppIds(List.of(1L), 2000)).thenReturn(List.of(
                appGoods(11L, 1L, 100L), appGoods(12L, 1L, 101L), appGoods(13L, 1L, 102L)));
        when(appMarketStoreGoodsApi.listDetailByGoodsIds(List.of(100L, 101L, 102L)))
                .thenReturn(List.of(vo(100L, "商品A"), vo(101L, "商品B"), vo(102L, "商品C")));

        Page<AppMarketGoodsSelectRes> page = appMarketGoodsDomain.select(selectQuery(2, 1));

        assertEquals(3, page.getTotal());
        assertEquals(1, page.getRecords().size());
        assertEquals(101L, page.getRecords().get(0).getGoodsId());
    }

    @Test
    @DisplayName("选品: 候选行按上限2000查询")
    void select_shouldLimitCandidateRows() {
        when(appMarketAppRepository.listEffectiveApps(null, null))
                .thenReturn(List.of(app(1L, AppMarketEnum.AppType.PARTNER_ORDER, "合伙人一期")));
        when(appMarketAppGoodsRepository.listByAppIds(List.of(1L), 2000)).thenReturn(List.of(
                appGoods(11L, 1L, 100L)));
        when(appMarketStoreGoodsApi.listDetailByGoodsIds(List.of(100L)))
                .thenReturn(List.of(vo(100L, "商品A")));

        appMarketGoodsDomain.select(selectQuery(1, 10));

        verify(appMarketAppGoodsRepository).listByAppIds(List.of(1L), 2000);
    }

    private AppMarketAppDTO appWithRewards(Long id, String selfJindou, String selfCci,
                                           String directJindou, String directCci) {
        AppMarketAppDTO app = app(id, AppMarketEnum.AppType.PARTNER_ORDER, "应用" + id);
        AppMarketAppDetailConfig detailConfig = new AppMarketAppDetailConfig();
        AppMarketRewardScopeConfig scope = new AppMarketRewardScopeConfig();
        scope.setScopeType(AppMarketEnum.RewardScopeType.GOODS);
        scope.setRoleRewards(List.of(
                roleReward(FissionEnum.Role.ORDER_USER, selfJindou, selfCci),
                roleReward(FissionEnum.Role.DIRECT_PARENT, directJindou, directCci)));
        detailConfig.setRewardScopes(List.of(scope));
        app.setDetailConfig(detailConfig);
        return app;
    }

    private AppMarketRoleReward roleReward(FissionEnum.Role role, String jindouRatio, String cciRatio) {
        AppMarketRoleReward reward = new AppMarketRoleReward();
        reward.setRole(role);
        reward.setJindouRatio(jindouRatio == null ? null : new BigDecimal(jindouRatio));
        reward.setCciRatio(cciRatio == null ? null : new BigDecimal(cciRatio));
        return reward;
    }

    private AppMarketGoodsCardItemDTO cardItem(Long appId, Long goodsId) {
        AppMarketGoodsCardItemDTO item = new AppMarketGoodsCardItemDTO();
        item.setAppId(appId);
        item.setGoodsId(goodsId);
        return item;
    }

    private AppMarketAppOrderDTO paidOrder(Long appId, Long... storeSpuIds) {
        AppMarketAppOrderDTO order = new AppMarketAppOrderDTO();
        order.setAppId(appId);
        List<AppMarketAppOrderItemDTO> items = new ArrayList<>();
        for (Long storeSpuId : storeSpuIds) {
            AppMarketAppOrderItemDTO item = new AppMarketAppOrderItemDTO();
            item.setStoreSpuId(storeSpuId);
            items.add(item);
        }
        order.setItemSnapshot(items);
        return order;
    }

    private CciIncomePreviewRes previewRes(String... quantities) {
        CciIncomePreviewRes res = new CciIncomePreviewRes();
        res.setQuantities(java.util.Arrays.stream(quantities).map(BigDecimal::new).toList());
        return res;
    }

    private void login(Long accountId) {
        SecurityContextHolder.set(TokenConstants.DETAILS_ACCOUNT_ID, String.valueOf(accountId));
    }

    private static void assertDecimal(String expected, BigDecimal actual) {
        assertEquals(0, new BigDecimal(expected).compareTo(actual),
                () -> "expected " + expected + " but was " + actual);
    }

    @Test
    @DisplayName("商品卡: 按入参顺序返回并去重")
    void listCards_shouldKeepInputOrderAndDedupe() {
        AppMarketAppDTO app1 = app(1L, AppMarketEnum.AppType.PARTNER_ORDER, "应用1");
        AppMarketAppDTO app2 = app(2L, AppMarketEnum.AppType.PARTNER_ORDER, "应用2");
        when(appMarketAppRepository.listByIds(List.of(1L, 2L))).thenReturn(List.of(app1, app2));
        when(appMarketAppGoodsRepository.listByAppIds(List.of(1L, 2L))).thenReturn(List.of(
                appGoods(11L, 1L, 100L), appGoods(12L, 2L, 100L)));
        when(appMarketStoreGoodsApi.listDetailByGoodsIds(List.of(100L)))
                .thenReturn(List.of(vo(100L, "商品A")));

        List<AppMarketGoodsCardRes> rows = appMarketGoodsDomain.listCards(List.of(
                cardItem(1L, 100L), cardItem(2L, 100L), cardItem(1L, 100L)));

        assertEquals(2, rows.size());
        assertEquals(1L, rows.get(0).getAppId());
        assertEquals(2L, rows.get(1).getAppId());
        assertEquals(100L, rows.get(0).getGoodsId());
        verifyNoInteractions(appMarketAppOrderRepository, cciIncomeDomain);
    }

    @Test
    @DisplayName("商品卡: 停用/未生效应用、已移出商品跳过")
    void listCards_shouldSkipInvalidAppsAndRemovedGoods() {
        AppMarketAppDTO disabled = app(2L, AppMarketEnum.AppType.PARTNER_ORDER, "应用2");
        disabled.setStatus(CommonEnum.YesOrNo.NO);
        AppMarketAppDTO future = app(3L, AppMarketEnum.AppType.PARTNER_ORDER, "应用3");
        future.setEffectiveTime(LocalDateTime.now().plusDays(1));
        when(appMarketAppRepository.listByIds(List.of(1L, 2L, 3L, 4L))).thenReturn(List.of(
                app(1L, AppMarketEnum.AppType.PARTNER_ORDER, "应用1"), disabled, future));
        when(appMarketAppGoodsRepository.listByAppIds(List.of(1L))).thenReturn(List.of(
                appGoods(11L, 1L, 100L)));
        when(appMarketStoreGoodsApi.listDetailByGoodsIds(List.of(100L)))
                .thenReturn(List.of(vo(100L, "商品A")));

        List<AppMarketGoodsCardRes> rows = appMarketGoodsDomain.listCards(List.of(
                cardItem(1L, 100L), cardItem(2L, 101L), cardItem(3L, 102L),
                cardItem(4L, 103L), cardItem(1L, 104L)));

        assertEquals(1, rows.size());
        assertEquals(1L, rows.get(0).getAppId());
        assertEquals(100L, rows.get(0).getGoodsId());
    }

    @Test
    @DisplayName("商品卡: 铺货行失效剔除")
    void listCards_missingStoreGoods_shouldDropRow() {
        when(appMarketAppRepository.listByIds(List.of(1L)))
                .thenReturn(List.of(app(1L, AppMarketEnum.AppType.PARTNER_ORDER, "应用1")));
        when(appMarketAppGoodsRepository.listByAppIds(List.of(1L))).thenReturn(List.of(
                appGoods(11L, 1L, 100L)));
        when(appMarketStoreGoodsApi.listDetailByGoodsIds(List.of(100L))).thenReturn(List.of());

        assertTrue(appMarketGoodsDomain.listCards(List.of(cardItem(1L, 100L))).isEmpty());
    }

    @Test
    @DisplayName("商品卡: 未购按报单者比例, 已登录批量查已购")
    void listCards_notPurchased_shouldUseOrderUserReward() {
        login(500L);
        when(appMarketAppRepository.listByIds(List.of(1L)))
                .thenReturn(List.of(appWithRewards(1L, "5", "10", "8", "20")));
        when(appMarketAppGoodsRepository.listByAppIds(List.of(1L))).thenReturn(List.of(
                appGoods(11L, 1L, 100L)));
        when(appMarketStoreGoodsApi.listDetailByGoodsIds(List.of(100L)))
                .thenReturn(List.of(vo(100L, "商品A")));
        when(appMarketAppOrderRepository.listByAccountIdAndAppIds(500L, List.of(1L)))
                .thenReturn(List.of());
        when(cciIncomeDomain.preview(any(CciIncomePreviewReq.class))).thenReturn(previewRes("0.99"));

        List<AppMarketGoodsCardRes> rows = appMarketGoodsDomain.listCards(List.of(cardItem(1L, 100L)));

        assertEquals(1, rows.size());
        assertEquals(495L, rows.get(0).getJindouAmount().getCent());
        assertDecimal("0.99", rows.get(0).getCciQuantity());
        ArgumentCaptor<CciIncomePreviewReq> captor = ArgumentCaptor.forClass(CciIncomePreviewReq.class);
        verify(cciIncomeDomain).preview(captor.capture());
        assertEquals(990L, captor.getValue().getAmounts().get(0).getCent());
    }

    @Test
    @DisplayName("商品卡: 已购切换直推比例, 应用订单行存在即已购")
    void listCards_purchased_shouldUseDirectReward() {
        login(500L);
        when(appMarketAppRepository.listByIds(List.of(1L)))
                .thenReturn(List.of(appWithRewards(1L, "5", "10", "8", "20")));
        when(appMarketAppGoodsRepository.listByAppIds(List.of(1L))).thenReturn(List.of(
                appGoods(11L, 1L, 100L)));
        when(appMarketStoreGoodsApi.listDetailByGoodsIds(List.of(100L)))
                .thenReturn(List.of(vo(100L, "商品A")));
        when(appMarketAppOrderRepository.listByAccountIdAndAppIds(500L, List.of(1L)))
                .thenReturn(List.of(paidOrder(1L, 100L)));
        when(cciIncomeDomain.preview(any(CciIncomePreviewReq.class))).thenReturn(previewRes("1.98"));

        List<AppMarketGoodsCardRes> rows = appMarketGoodsDomain.listCards(List.of(cardItem(1L, 100L)));

        assertEquals(792L, rows.get(0).getJindouAmount().getCent());
        assertDecimal("1.98", rows.get(0).getCciQuantity());
        ArgumentCaptor<CciIncomePreviewReq> captor = ArgumentCaptor.forClass(CciIncomePreviewReq.class);
        verify(cciIncomeDomain).preview(captor.capture());
        assertEquals(1980L, captor.getValue().getAmounts().get(0).getCent());
    }

    @Test
    @DisplayName("商品卡: 同商品多应用各自角标与下单上下文")
    void listCards_sameGoodsMultipleApps_shouldReturnIndependentRows() {
        when(appMarketAppRepository.listByIds(List.of(1L, 2L))).thenReturn(List.of(
                appWithRewards(1L, "5", "10", "8", "20"),
                app(2L, AppMarketEnum.AppType.PARTNER_ORDER, "应用2")));
        when(appMarketAppGoodsRepository.listByAppIds(List.of(1L, 2L))).thenReturn(List.of(
                appGoods(11L, 1L, 100L), appGoods(12L, 2L, 100L)));
        when(appMarketStoreGoodsApi.listDetailByGoodsIds(List.of(100L)))
                .thenReturn(List.of(vo(100L, "商品A")));
        when(cciIncomeDomain.preview(any(CciIncomePreviewReq.class))).thenReturn(previewRes("0.99"));

        List<AppMarketGoodsCardRes> rows = appMarketGoodsDomain.listCards(List.of(
                cardItem(1L, 100L), cardItem(2L, 100L)));

        assertEquals(2, rows.size());
        assertEquals(495L, rows.get(0).getJindouAmount().getCent());
        assertDecimal("0.99", rows.get(0).getCciQuantity());
        assertEquals(AppMarketOrderBizSource.BIZ_TYPE, rows.get(0).getBizType());
        assertEquals(1L, AppMarketOrderBizSource.parseAppId(rows.get(0).getBizParam()));
        assertEquals(0L, rows.get(1).getJindouAmount().getCent());
        assertDecimal("0", rows.get(1).getCciQuantity());
        assertEquals(2L, AppMarketOrderBizSource.parseAppId(rows.get(1).getBizParam()));
    }

    @Test
    @DisplayName("商品卡: 换算配置非法时 CCI 为 0 且请求成功")
    void listCards_previewInvalid_shouldZeroCciAndSucceed() {
        when(appMarketAppRepository.listByIds(List.of(1L)))
                .thenReturn(List.of(appWithRewards(1L, "5", "10", "8", "20")));
        when(appMarketAppGoodsRepository.listByAppIds(List.of(1L))).thenReturn(List.of(
                appGoods(11L, 1L, 100L)));
        when(appMarketStoreGoodsApi.listDetailByGoodsIds(List.of(100L)))
                .thenReturn(List.of(vo(100L, "商品A")));
        when(cciIncomeDomain.preview(any(CciIncomePreviewReq.class)))
                .thenThrow(new BusinessException(BaseErrorCode.PARAM, "配置非法"));

        List<AppMarketGoodsCardRes> rows = appMarketGoodsDomain.listCards(List.of(cardItem(1L, 100L)));

        assertEquals(1, rows.size());
        assertEquals(495L, rows.get(0).getJindouAmount().getCent());
        assertDecimal("0", rows.get(0).getCciQuantity());
    }

    @Test
    @DisplayName("商品卡: 未登录不查已购且按报单者口径")
    void listCards_unlogged_shouldSkipPurchaseQuery() {
        when(appMarketAppRepository.listByIds(List.of(1L)))
                .thenReturn(List.of(appWithRewards(1L, "5", "10", "8", "20")));
        when(appMarketAppGoodsRepository.listByAppIds(List.of(1L))).thenReturn(List.of(
                appGoods(11L, 1L, 100L)));
        when(appMarketStoreGoodsApi.listDetailByGoodsIds(List.of(100L)))
                .thenReturn(List.of(vo(100L, "商品A")));
        when(cciIncomeDomain.preview(any(CciIncomePreviewReq.class))).thenReturn(previewRes("0.99"));

        List<AppMarketGoodsCardRes> rows = appMarketGoodsDomain.listCards(List.of(cardItem(1L, 100L)));

        assertEquals(495L, rows.get(0).getJindouAmount().getCent());
        assertDecimal("0.99", rows.get(0).getCciQuantity());
        verifyNoInteractions(appMarketAppOrderRepository);
    }

    @Test
    @DisplayName("商品卡: 对应角色比例缺失时角标为 0")
    void listCards_missingRoleReward_shouldShowZero() {
        when(appMarketAppRepository.listByIds(List.of(1L)))
                .thenReturn(List.of(app(1L, AppMarketEnum.AppType.PARTNER_ORDER, "应用1")));
        when(appMarketAppGoodsRepository.listByAppIds(List.of(1L))).thenReturn(List.of(
                appGoods(11L, 1L, 100L)));
        when(appMarketStoreGoodsApi.listDetailByGoodsIds(List.of(100L)))
                .thenReturn(List.of(vo(100L, "商品A")));

        List<AppMarketGoodsCardRes> rows = appMarketGoodsDomain.listCards(List.of(cardItem(1L, 100L)));

        assertEquals(0L, rows.get(0).getJindouAmount().getCent());
        assertDecimal("0", rows.get(0).getCciQuantity());
        verifyNoInteractions(cciIncomeDomain);
    }
}
