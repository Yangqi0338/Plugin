package com.newzkl.platform.plugin.activity.application.service;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.newzkl.platform.plugin.activity.application.service.impl.CciActivityServiceImpl;
import com.newzkl.platform.base.biz.market.domain.adapt.api.GoodsApi;
import com.newzkl.platform.plugin.activity.domain.adapt.api.CciStoreGoodsApi;
import com.newzkl.platform.plugin.activity.domain.service.CciActivityDomain;
import com.newzkl.platform.plugin.activity.model.dto.CciActivityAggregateDTO;
import com.newzkl.platform.plugin.activity.model.dto.CciActivityDTO;
import com.newzkl.platform.plugin.activity.model.dto.CciActivityGoodsDTO;
import com.newzkl.platform.plugin.activity.model.dto.CciChannelGoodsDTO;
import com.newzkl.platform.plugin.activity.model.query.CciActivityQuery;
import com.newzkl.platform.plugin.activity.model.query.CciChannelGoodsQuery;
import com.newzkl.platform.base.common.core.model.exception.PlatformException;
import com.newzkl.platform.base.common.core.model.money.Money;
import com.newzkl.platform.base.common.ddd.facade.ApiSpuVO;
import com.newzkl.platform.base.common.ddd.facade.StoreGoodsDetailRpcVO;
import com.newzkl.platform.base.common.ddd.model.auth.SecurityUtils;
import com.newzkl.platform.base.common.ddd.model.enums.account.AccountEnum;
import com.newzkl.platform.base.common.ddd.model.enums.market.CciActivityEnum;
import com.newzkl.platform.base.common.ddd.model.vo.DisplayTagVO;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.MockedStatic;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.eq;
import static org.mockito.Mockito.mockStatic;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

/**
 * CciActivityService 编排层测试 (列表商品数 / 详情补商品集 / 选品在活动标记)
 *
 * @author noah
 */
@DisplayName("CCI 活动管理端编排")
@ExtendWith(MockitoExtension.class)
class CciActivityServiceImplTest {

    @Mock
    private CciActivityDomain cciActivityDomain;

    @Mock
    private CciStoreGoodsApi storeGoodsApi;

    @Mock
    private GoodsApi goodsApi;

    @InjectMocks
    private CciActivityServiceImpl service;

    @Test
    @DisplayName("活动分页逐行填充有效商品数")
    void page_fillsGoodsCountPerRow() {
        CciActivityDTO first = new CciActivityDTO();
        first.setId(1L);
        first.setType(CciActivityEnum.Type.PARTNER);
        CciActivityDTO second = new CciActivityDTO();
        second.setId(2L);
        second.setType(CciActivityEnum.Type.ONLINE_STORE);
        Page<CciActivityDTO> page = new Page<>(1, 10, 2);
        page.setRecords(List.of(first, second));
        when(cciActivityDomain.page(any(CciActivityQuery.class))).thenReturn(page);
        when(cciActivityDomain.goodsCount(1L)).thenReturn(3L);
        when(cciActivityDomain.goodsCount(2L)).thenReturn(0L);

        Page<CciActivityDTO> result = service.page(new CciActivityQuery());

        assertEquals(3L, result.getRecords().get(0).getGoodsCount());
        assertEquals(0L, result.getRecords().get(1).getGoodsCount());
        assertEquals(CciActivityEnum.Type.PARTNER, result.getRecords().get(0).getType());
        assertEquals(CciActivityEnum.Type.ONLINE_STORE, result.getRecords().get(1).getType());
    }

    @Test
    @DisplayName("详情聚合补有效商品集并富化铺货侧实时信息, 不存在抛业务异常")
    void detail_fillsGoodsAndThrowsWhenAbsent() {
        CciActivityAggregateDTO aggregate = new CciActivityAggregateDTO();
        aggregate.setActivity(new CciActivityDTO());
        when(cciActivityDomain.detailAggregate(1L)).thenReturn(aggregate);
        when(cciActivityDomain.listGoods(1L)).thenReturn(List.of());

        assertNotNull(service.detail(1L).getGoods());

        when(cciActivityDomain.detailAggregate(2L)).thenReturn(null);
        assertThrows(PlatformException.class, () -> service.detail(2L));
    }

    @Test
    @DisplayName("详情商品行按渠道富化铺货侧实时信息, 缺铺货行剔除")
    void detail_enrichesGoodsFromStoreGoodsAndDropsLostRows() {
        CciActivityAggregateDTO aggregate = new CciActivityAggregateDTO();
        aggregate.setActivity(new CciActivityDTO());
        when(cciActivityDomain.detailAggregate(1L)).thenReturn(aggregate);
        CciActivityGoodsDTO kept = goodsRow(11L, 10L);
        CciActivityGoodsDTO lost = goodsRow(12L, 20L);
        when(cciActivityDomain.listGoods(1L)).thenReturn(new ArrayList<>(List.of(kept, lost)));
        Page<StoreGoodsDetailRpcVO> page = new Page<>(1, 10, 1);
        page.setRecords(List.of(spuVo(10L)));
        when(storeGoodsApi.pageChannelSpuDetail(any())).thenReturn(page);
        when(goodsApi.spuListByIds(any())).thenReturn(List.of(goodsCenterSpu(10L)));
        when(goodsApi.skuListBySpuIds(any())).thenReturn(List.of());

        List<CciActivityGoodsDTO> goods = service.detail(1L).getGoods();

        assertEquals(1, goods.size());
        CciActivityGoodsDTO row = goods.get(0);
        assertEquals(11L, row.getId());
        assertEquals("特仑苏", row.getGoodsName());
        assertEquals(Money.of(12300L), row.getSellPrice());
        assertEquals(7, row.getSellNum());
        assertEquals("P123456789123", row.getSpuCode());
        assertEquals("手机", row.getCategoryName());
        assertEquals(Money.of(100L), row.getSellPriceBegan());
        assertEquals(Money.of(266601L), row.getSellPriceEnd());
        assertEquals(Money.of(499901L), row.getMarketPriceEnd());
        ArgumentCaptor<CciChannelGoodsQuery> captor = ArgumentCaptor.forClass(CciChannelGoodsQuery.class);
        verify(storeGoodsApi).pageChannelSpuDetail(captor.capture());
        assertEquals(5L, captor.getValue().getChannelId());
        assertEquals(List.of(10L, 20L), captor.getValue().getSpuIdList());
        assertTrue(captor.getValue().isNonPaged());
    }

    @Test
    @DisplayName("详情商品行按当前登录者身份回填展示标签, 剔除行不参与标签查询")
    void detail_fillsDisplayTagsByIdentityAndSkipsLostRows() {
        CciActivityAggregateDTO aggregate = new CciActivityAggregateDTO();
        aggregate.setActivity(new CciActivityDTO());
        when(cciActivityDomain.detailAggregate(1L)).thenReturn(aggregate);
        CciActivityGoodsDTO kept = goodsRow(11L, 10L);
        CciActivityGoodsDTO lost = goodsRow(12L, 20L);
        when(cciActivityDomain.listGoods(1L)).thenReturn(new ArrayList<>(List.of(kept, lost)));
        Page<StoreGoodsDetailRpcVO> page = new Page<>(1, 10, 1);
        page.setRecords(List.of(spuVo(10L)));
        when(storeGoodsApi.pageChannelSpuDetail(any())).thenReturn(page);
        when(goodsApi.spuListByIds(any())).thenReturn(List.of());
        when(goodsApi.skuListBySpuIds(any())).thenReturn(List.of());
        try (MockedStatic<SecurityUtils> security = mockStatic(SecurityUtils.class)) {
            security.when(SecurityUtils::getIdentity).thenReturn(AccountEnum.Identity.PLATFORM);
            security.when(SecurityUtils::getClientOrNull).thenReturn(AccountEnum.Client.ADMIN);
            when(goodsApi.tagsByIds(List.of(10L), 1L)).thenReturn(Map.of(10L, List.of(new DisplayTagVO("EVIDENCE", null))));

            List<CciActivityGoodsDTO> goods = service.detail(1L).getGoods();

            assertEquals(1, goods.size());
            assertEquals("EVIDENCE", goods.get(0).getTags().get(0).code());
            verify(goodsApi).tagsByIds(eq(List.of(10L)), eq(1L));
        }
    }

    @Test
    @DisplayName("C 端用户身份标签查询一律按会员口径传身份编码")
    void detail_userClientDowngradesToMemberIdentity() {
        CciActivityAggregateDTO aggregate = new CciActivityAggregateDTO();
        aggregate.setActivity(new CciActivityDTO());
        when(cciActivityDomain.detailAggregate(1L)).thenReturn(aggregate);
        when(cciActivityDomain.listGoods(1L)).thenReturn(new ArrayList<>(List.of(goodsRow(11L, 10L))));
        Page<StoreGoodsDetailRpcVO> page = new Page<>(1, 10, 1);
        page.setRecords(List.of(spuVo(10L)));
        when(storeGoodsApi.pageChannelSpuDetail(any())).thenReturn(page);
        when(goodsApi.spuListByIds(any())).thenReturn(List.of());
        when(goodsApi.skuListBySpuIds(any())).thenReturn(List.of());
        when(goodsApi.tagsByIds(any(), any())).thenReturn(Map.of());
        try (MockedStatic<SecurityUtils> security = mockStatic(SecurityUtils.class)) {
            security.when(SecurityUtils::getIdentity).thenReturn(AccountEnum.Identity.SUPPLIER);
            security.when(SecurityUtils::getClientOrNull).thenReturn(AccountEnum.Client.USER);

            service.detail(1L);

            verify(goodsApi).tagsByIds(eq(List.of(10L)), eq(1000L));
        }
    }

    private CciActivityGoodsDTO goodsRow(Long id, Long spuId) {
        CciActivityGoodsDTO dto = new CciActivityGoodsDTO();
        dto.setId(id);
        dto.setActivityId(1L);
        dto.setChannelId(5L);
        dto.setSpuId(spuId);
        return dto;
    }

    private StoreGoodsDetailRpcVO spuVo(Long spuId) {
        StoreGoodsDetailRpcVO vo = new StoreGoodsDetailRpcVO();
        vo.setSpuId(spuId);
        vo.setSpuName("特仑苏");
        vo.setSellPrice(Money.of(12300L));
        vo.setSellNum(7);
        return vo;
    }

    private ApiSpuVO goodsCenterSpu(Long spuId) {
        ApiSpuVO spu = new ApiSpuVO();
        spu.setId(spuId);
        spu.setCode("P123456789123");
        spu.setCategoryName("手机");
        spu.setSalePriceBegan(Money.of(100L));
        spu.setSalePriceEnd(Money.of(266601L));
        spu.setSupplierPriceBegan(Money.of(1000L));
        spu.setSupplierPriceEnd(Money.of(300001L));
        spu.setMarketPriceBegan(Money.of(2000L));
        spu.setMarketPriceEnd(Money.of(499901L));
        spu.setUnitPrice(Money.of(3000L));
        return spu;
    }

    @Test
    @DisplayName("选品分页按活动有效商品集回填 inActivity 标记")
    void channelGoods_marksInActivity() {
        CciChannelGoodsQuery query = new CciChannelGoodsQuery();
        query.setActivityId(1L);
        query.setChannelId(100L);
        CciChannelGoodsDTO inActivity = new CciChannelGoodsDTO();
        inActivity.setSpuId(10L);
        CciChannelGoodsDTO notInActivity = new CciChannelGoodsDTO();
        notInActivity.setSpuId(20L);
        Page<CciChannelGoodsDTO> page = new Page<>(1, 10, 2);
        page.setRecords(List.of(inActivity, notInActivity));
        when(storeGoodsApi.pageChannelSelectedSpu(query)).thenReturn(page);
        when(cciActivityDomain.validSpuIds(eq(1L))).thenReturn(List.of(10L));

        Page<CciChannelGoodsDTO> result = service.channelGoods(query);

        assertTrue(result.getRecords().get(0).getInActivity());
        assertFalse(result.getRecords().get(1).getInActivity());
    }
}
