package com.newzkl.platform.plugin.activity.application.service;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.newzkl.platform.base.common.core.model.constants.TokenConstants;
import com.newzkl.platform.base.common.core.utils.spring.SecurityContextHolder;
import com.newzkl.platform.plugin.activity.application.service.impl.CciActivityGoodsServiceImpl;
import com.newzkl.platform.plugin.activity.domain.adapt.api.CciStoreGoodsApi;
import com.newzkl.platform.plugin.activity.domain.adapt.api.OrderApi;
import com.newzkl.platform.plugin.activity.domain.service.CciActivityDomain;
import com.newzkl.platform.plugin.activity.model.dto.CciActivityAggregateDTO;
import com.newzkl.platform.plugin.activity.model.dto.CciActivityAwardDTO;
import com.newzkl.platform.plugin.activity.model.dto.CciActivityDTO;
import com.newzkl.platform.plugin.activity.model.dto.CciActivityGoodsDTO;
import com.newzkl.platform.plugin.activity.model.query.CciActivityGoodsSelectQuery;
import com.newzkl.platform.plugin.activity.model.query.CciChannelGoodsQuery;
import com.newzkl.platform.plugin.activity.model.req.CciActivityGoodsListReq;
import com.newzkl.platform.plugin.activity.model.res.CciActivityGoodsSelectRes;
import com.newzkl.platform.plugin.activity.model.res.CciActivityGoodsShowRes;
import com.newzkl.platform.base.common.core.model.enums.CommonEnum;
import com.newzkl.platform.base.common.core.model.money.Money;
import com.newzkl.platform.base.common.ddd.facade.StoreGoodsDetailRpcVO;
import com.newzkl.platform.base.common.ddd.model.enums.goods.SpuEnum;
import com.newzkl.platform.base.common.ddd.model.enums.goods.StoreGoodsEnum;
import com.newzkl.platform.base.common.ddd.model.enums.market.CciActivityEnum;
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
import java.util.List;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

/**
 * CciActivityGoodsService C 端列表编排测试
 *
 * @author noah
 */
@DisplayName("C 端活动商品列表")
@ExtendWith(MockitoExtension.class)
class CciActivityGoodsServiceImplTest {

    @Mock
    private CciActivityDomain cciActivityDomain;

    @Mock
    private CciStoreGoodsApi storeGoodsApi;

    @Mock
    private OrderApi orderApi;

    @InjectMocks
    private CciActivityGoodsServiceImpl service;

    /**
     * 每例后清除线程身份上下文
     */
    @AfterEach
    void tearDown() {
        SecurityContextHolder.remove();
    }

    private CciActivityGoodsDTO goodsRow() {
        CciActivityGoodsDTO dto = new CciActivityGoodsDTO();
        dto.setId(1L);
        dto.setActivityId(1L);
        dto.setChannelId(5L);
        dto.setGoodsId(910L);
        dto.setSpuId(10L);
        dto.setSkuId(100L);
        dto.setState(CommonEnum.YesOrNo.YES);
        return dto;
    }

    @Test
    @DisplayName("选品分页汇总全部进行中活动商品并走铺货侧富化")
    void select_enrichesFromStoreGoodsAndMatchesRow() {
        CciActivityGoodsSelectQuery query = new CciActivityGoodsSelectQuery();
        query.setName("苹果");
        query.setPageNo(1);
        query.setPageSize(10);
        when(cciActivityDomain.page(any())).thenReturn(activityPage(1L));
        when(cciActivityDomain.checkActivityUsable(1L)).thenReturn(true);
        when(cciActivityDomain.listGoods(1L)).thenReturn(List.of(goodsRow()));
        Page<StoreGoodsDetailRpcVO> page = new Page<>(1, 10, 1);
        page.setRecords(List.of(spuVo(10L)));
        when(storeGoodsApi.pageChannelSpuDetail(any())).thenReturn(page);

        Page<CciActivityGoodsSelectRes> result = service.select(query);

        assertEquals(1, result.getTotal());
        assertEquals(1, result.getRecords().size());
        CciActivityGoodsSelectRes row = result.getRecords().get(0);
        assertEquals(1L, row.getId());
        assertEquals(1L, row.getActivityId());
        assertEquals(10L, row.getSpuId());
        assertEquals(100L, row.getSkuId());
        assertEquals("特仑苏", row.getSpuName());
        assertEquals(Money.of(12300L), row.getSellPrice());
        assertEquals(7, row.getSellNum());
        assertEquals(CommonEnum.YesOrNo.YES, row.getGoodsState());
        ArgumentCaptor<CciChannelGoodsQuery> captor = ArgumentCaptor.forClass(CciChannelGoodsQuery.class);
        verify(storeGoodsApi).pageChannelSpuDetail(captor.capture());
        assertEquals(5L, captor.getValue().getChannelId());
        assertEquals(List.of(10L), captor.getValue().getSpuIdList());
        assertEquals("苹果", captor.getValue().getName());
    }

    @Test
    @DisplayName("选品分页剔除无铺货行的商品")
    void select_dropsRowWithoutStoreGoods() {
        CciActivityGoodsSelectQuery query = new CciActivityGoodsSelectQuery();
        CciActivityGoodsDTO lost = goodsRow();
        lost.setId(2L);
        lost.setSpuId(11L);
        when(cciActivityDomain.page(any())).thenReturn(activityPage(1L));
        when(cciActivityDomain.checkActivityUsable(1L)).thenReturn(true);
        when(cciActivityDomain.listGoods(1L)).thenReturn(List.of(goodsRow(), lost));
        Page<StoreGoodsDetailRpcVO> page = new Page<>(1, 10, 1);
        page.setRecords(List.of(spuVo(10L)));
        when(storeGoodsApi.pageChannelSpuDetail(any())).thenReturn(page);

        Page<CciActivityGoodsSelectRes> result = service.select(query);

        assertEquals(1, result.getRecords().size());
        assertEquals(10L, result.getRecords().get(0).getSpuId());
    }

    @Test
    @DisplayName("无进行中活动返回空页不报错")
    void select_noRunningActivity_returnsEmptyPage() {
        when(cciActivityDomain.page(any())).thenReturn(new Page<>());

        Page<CciActivityGoodsSelectRes> result = service.select(new CciActivityGoodsSelectQuery());

        assertTrue(result.getRecords().isEmpty());
        assertEquals(0, result.getTotal());
    }

    @Test
    @DisplayName("按 goodsId 集展示: CCI 取第一代固定值, 佣金按销售价乘比例")
    void listByIds_computesCciAndCommission() {
        CciActivityGoodsListReq req = new CciActivityGoodsListReq();
        req.setGoodsIds(List.of(910L));
        when(cciActivityDomain.listGoodsByIds(List.of(910L))).thenReturn(List.of(goodsRow()));
        when(cciActivityDomain.checkActivityUsable(1L)).thenReturn(true);
        when(cciActivityDomain.detailAggregate(1L)).thenReturn(aggregateWithSelfAward(new BigDecimal("10")));
        Page<StoreGoodsDetailRpcVO> page = new Page<>();
        page.setRecords(List.of(spuVo(10L)));
        when(storeGoodsApi.pageChannelSpuDetail(any())).thenReturn(page);

        List<CciActivityGoodsShowRes> result = service.listByIds(req);

        assertEquals(1, result.size());
        CciActivityGoodsShowRes row = result.get(0);
        assertEquals(Money.of(255L), row.getCciAmount());
        assertEquals(Money.of(12300L).percent(10.0), row.getCommissionAmount());
    }

    @Test
    @DisplayName("按 goodsId 集展示: 无效行与不可用活动的行剔除, 顺序按入参")
    void listByIds_filtersInvalidAndKeepsInputOrder() {
        CciActivityGoodsListReq req = new CciActivityGoodsListReq();
        req.setGoodsIds(List.of(911L, 910L));
        CciActivityGoodsDTO row1 = goodsRow();
        CciActivityGoodsDTO row2 = goodsRow();
        row2.setId(2L);
        row2.setGoodsId(911L);
        row2.setSpuId(11L);
        when(cciActivityDomain.listGoodsByIds(List.of(911L, 910L))).thenReturn(List.of(row1, row2));
        when(cciActivityDomain.checkActivityUsable(1L)).thenReturn(true);
        when(cciActivityDomain.detailAggregate(1L)).thenReturn(aggregateWithSelfAward(new BigDecimal("10")));
        Page<StoreGoodsDetailRpcVO> page = new Page<>();
        page.setRecords(List.of(spuVo(10L)));
        when(storeGoodsApi.pageChannelSpuDetail(any())).thenReturn(page);

        List<CciActivityGoodsShowRes> result = service.listByIds(req);

        // spuId=11 无铺货行被剔除, 仅剩 goodsId=910 行, 且顺序校验不抛错
        assertEquals(1, result.size());
        assertEquals(1L, result.get(0).getId());
        assertEquals(910L, result.get(0).getGoodsId());
    }

    @Test
    @DisplayName("按 goodsId 集展示: 无奖励配置时 CCI 与佣金显示 0")
    void listByIds_missingAwardShowsZero() {
        CciActivityGoodsListReq req = new CciActivityGoodsListReq();
        req.setGoodsIds(List.of(910L));
        when(cciActivityDomain.listGoodsByIds(List.of(910L))).thenReturn(List.of(goodsRow()));
        when(cciActivityDomain.checkActivityUsable(1L)).thenReturn(true);
        when(cciActivityDomain.detailAggregate(1L)).thenReturn(new CciActivityAggregateDTO());
        Page<StoreGoodsDetailRpcVO> page = new Page<>();
        page.setRecords(List.of(spuVo(10L)));
        when(storeGoodsApi.pageChannelSpuDetail(any())).thenReturn(page);

        List<CciActivityGoodsShowRes> result = service.listByIds(req);

        assertEquals(1, result.size());
        assertEquals(Money.ZERO, result.get(0).getCciAmount());
        assertEquals(Money.ZERO, result.get(0).getCommissionAmount());
    }

    @Test
    @DisplayName("按 goodsId 集展示: 佣金 FIXED 取配置金额, CCI PERCENT 按销售价折算")
    void listByIds_computesByAwardUnits() {
        CciActivityGoodsListReq req = new CciActivityGoodsListReq();
        req.setGoodsIds(List.of(910L));
        when(cciActivityDomain.listGoodsByIds(List.of(910L))).thenReturn(List.of(goodsRow()));
        when(cciActivityDomain.checkActivityUsable(1L)).thenReturn(true);
        when(cciActivityDomain.detailAggregate(1L)).thenReturn(aggregateWithSelfAwardUnits(new BigDecimal("20"), new BigDecimal("5")));
        Page<StoreGoodsDetailRpcVO> page = new Page<>();
        page.setRecords(List.of(spuVo(10L)));
        when(storeGoodsApi.pageChannelSpuDetail(any())).thenReturn(page);

        List<CciActivityGoodsShowRes> result = service.listByIds(req);

        assertEquals(1, result.size());
        // 佣金 FIXED: 20 元直接展示; CCI PERCENT: 123.00 × 5% = 6.15 个
        assertEquals(Money.of("20.00"), result.get(0).getCommissionAmount());
        assertEquals(Money.of(12300L).percent(5.0), result.get(0).getCciAmount());
    }

    @Test
    @DisplayName("已购切换配置: 买过该商品的行走直推 (gen 1), 未买过的行走自返 (gen 0)")
    void listByIds_switchsAwardByPurchased() {
        SecurityContextHolder.set(TokenConstants.DETAILS_ACCOUNT_ID, "66");
        CciActivityGoodsListReq req = new CciActivityGoodsListReq();
        req.setGoodsIds(List.of(910L, 911L));
        CciActivityGoodsDTO bought = goodsRow();
        CciActivityGoodsDTO notBought = goodsRow();
        notBought.setId(2L);
        notBought.setGoodsId(911L);
        notBought.setSpuId(11L);
        when(cciActivityDomain.listGoodsByIds(List.of(910L, 911L))).thenReturn(List.of(bought, notBought));
        when(cciActivityDomain.checkActivityUsable(1L)).thenReturn(true);
        when(cciActivityDomain.detailAggregate(1L)).thenReturn(aggregateWithSelfAndDirect(new BigDecimal("10"), new BigDecimal("20")));
        when(orderApi.purchasedStoreGoodsIds(66L, List.of(910L, 911L))).thenReturn(Set.of(910L));
        Page<StoreGoodsDetailRpcVO> page = new Page<>();
        page.setRecords(List.of(spuVo(10L), spuVo(11L)));
        when(storeGoodsApi.pageChannelSpuDetail(any())).thenReturn(page);

        List<CciActivityGoodsShowRes> result = service.listByIds(req);

        // 买过 (goodsId=910): 直推 gen 1 → CCI 510 固定, 佣金 123.00 × 20%
        // 未买过 (goodsId=911): 自返 gen 0 → CCI 255 固定, 佣金 123.00 × 10%
        assertEquals(2, result.size());
        assertEquals(Money.of(510L), result.get(0).getCciAmount());
        assertEquals(Money.of(12300L).percent(20.0), result.get(0).getCommissionAmount());
        assertEquals(Money.of(255L), result.get(1).getCciAmount());
        assertEquals(Money.of(12300L).percent(10.0), result.get(1).getCommissionAmount());
    }

    @Test
    @DisplayName("已购但无直推 (gen 1) 配置: CCI 与佣金显示 0")
    void listByIds_purchasedWithoutDirectAwardShowsZero() {
        SecurityContextHolder.set(TokenConstants.DETAILS_ACCOUNT_ID, "66");
        CciActivityGoodsListReq req = new CciActivityGoodsListReq();
        req.setGoodsIds(List.of(910L));
        when(cciActivityDomain.listGoodsByIds(List.of(910L))).thenReturn(List.of(goodsRow()));
        when(cciActivityDomain.checkActivityUsable(1L)).thenReturn(true);
        when(cciActivityDomain.detailAggregate(1L)).thenReturn(aggregateWithSelfAward(new BigDecimal("10")));
        when(orderApi.purchasedStoreGoodsIds(66L, List.of(910L))).thenReturn(Set.of(910L));
        Page<StoreGoodsDetailRpcVO> page = new Page<>();
        page.setRecords(List.of(spuVo(10L)));
        when(storeGoodsApi.pageChannelSpuDetail(any())).thenReturn(page);

        List<CciActivityGoodsShowRes> result = service.listByIds(req);

        assertEquals(1, result.size());
        assertEquals(Money.ZERO, result.get(0).getCciAmount());
        assertEquals(Money.ZERO, result.get(0).getCommissionAmount());
    }

    @Test
    @DisplayName("未登录等价未买过: 全走自返配置且不发起订单域查询")
    void listByIds_noLoginUsesSelfAwardSkipsPurchaseQuery() {
        CciActivityGoodsListReq req = new CciActivityGoodsListReq();
        req.setGoodsIds(List.of(910L));
        when(cciActivityDomain.listGoodsByIds(List.of(910L))).thenReturn(List.of(goodsRow()));
        when(cciActivityDomain.checkActivityUsable(1L)).thenReturn(true);
        when(cciActivityDomain.detailAggregate(1L)).thenReturn(aggregateWithSelfAndDirect(new BigDecimal("10"), new BigDecimal("20")));
        Page<StoreGoodsDetailRpcVO> page = new Page<>();
        page.setRecords(List.of(spuVo(10L)));
        when(storeGoodsApi.pageChannelSpuDetail(any())).thenReturn(page);

        List<CciActivityGoodsShowRes> result = service.listByIds(req);

        assertEquals(1, result.size());
        assertEquals(Money.of(255L), result.get(0).getCciAmount());
        assertEquals(Money.of(12300L).percent(10.0), result.get(0).getCommissionAmount());
        verifyNoInteractions(orderApi);
    }

    private Page<CciActivityDTO> activityPage(Long... ids) {
        Page<CciActivityDTO> page = new Page<>(1, 10, ids.length);
        page.setRecords(java.util.Arrays.stream(ids).map(id -> {
            CciActivityDTO dto = new CciActivityDTO();
            dto.setId(id);
            return dto;
        }).toList());
        return page;
    }

    private StoreGoodsDetailRpcVO spuVo(Long spuId) {
        StoreGoodsDetailRpcVO vo = new StoreGoodsDetailRpcVO();
        vo.setGoodsId(900L + spuId);
        vo.setSpuId(spuId);
        vo.setChannelId(5L);
        vo.setSpuName("特仑苏");
        vo.setSpuImg("http://img/milk.png");
        vo.setSellPrice(Money.of(12300L));
        vo.setSellNum(7);
        vo.setUpTime(LocalDateTime.of(2026, 11, 20, 14, 26, 34));
        vo.setState(StoreGoodsEnum.State.LISTED);
        vo.setSpuState(SpuEnum.State.SALE);
        return vo;
    }

    private CciActivityAggregateDTO aggregateWithSelfAward(BigDecimal rate) {
        CciActivityDTO activity = new CciActivityDTO();
        activity.setId(1L);
        CciActivityAggregateDTO aggregate = new CciActivityAggregateDTO();
        aggregate.setActivity(activity);
        CciActivityAwardDTO award = new CciActivityAwardDTO();
        award.setGeneration(0);
        award.setCommissionRate(rate);
        award.setCciAmount(Money.of(255L));
        aggregate.setAwards(List.of(award));
        return aggregate;
    }

    /**
     * 双代际奖励配置: 自返 (gen 0) + 直推 (gen 1)
     *
     * @param selfCommissionRate 自返佣金比例数 (%), CCI 固定 255 个
     * @param directCommissionRate 直推佣金比例数 (%), CCI 固定 510 个
     */
    private CciActivityAggregateDTO aggregateWithSelfAndDirect(BigDecimal selfCommissionRate, BigDecimal directCommissionRate) {
        CciActivityDTO activity = new CciActivityDTO();
        activity.setId(1L);
        CciActivityAggregateDTO aggregate = new CciActivityAggregateDTO();
        aggregate.setActivity(activity);
        CciActivityAwardDTO self = new CciActivityAwardDTO();
        self.setGeneration(0);
        self.setCommissionRate(selfCommissionRate);
        self.setCciAmount(Money.of(255L));
        CciActivityAwardDTO direct = new CciActivityAwardDTO();
        direct.setGeneration(1);
        direct.setCommissionRate(directCommissionRate);
        direct.setCciAmount(Money.of(510L));
        aggregate.setAwards(List.of(self, direct));
        return aggregate;
    }

    /**
     * 第一代奖励配置带单位: 佣金 FIXED / CCI PERCENT
     *
     * @param rate 佣金奖励值 (FIXED 下为金额元)
     * @param cciRate CCI 奖励比例数 (%)
     */
    private CciActivityAggregateDTO aggregateWithSelfAwardUnits(BigDecimal rate, BigDecimal cciRate) {
        CciActivityDTO activity = new CciActivityDTO();
        activity.setId(1L);
        CciActivityAggregateDTO aggregate = new CciActivityAggregateDTO();
        aggregate.setActivity(activity);
        CciActivityAwardDTO award = new CciActivityAwardDTO();
        award.setGeneration(0);
        award.setCommissionRate(rate);
        award.setCommissionUnit(CciActivityEnum.AwardUnit.FIXED);
        award.setCciRate(cciRate);
        award.setCciUnit(CciActivityEnum.AwardUnit.PERCENT);
        aggregate.setAwards(List.of(award));
        return aggregate;
    }
}
