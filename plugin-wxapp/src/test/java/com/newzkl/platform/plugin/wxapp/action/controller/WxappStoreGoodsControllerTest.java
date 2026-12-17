package com.newzkl.platform.plugin.wxapp.action.controller;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.newzkl.platform.base.biz.store.application.service.StoreGoodsService;
import com.newzkl.platform.base.biz.store.application.service.StoreGoodsTagService;
import com.newzkl.platform.base.biz.store.domain.storeGoods.StoreGoodsDomain;
import com.newzkl.platform.base.biz.store.model.query.StoreGoodsQuery;
import com.newzkl.platform.base.biz.store.model.query.DistributionRandomQuery;
import com.newzkl.platform.base.biz.store.model.res.DistributionGoodsDetailRes;
import com.newzkl.platform.base.biz.store.model.vo.DistributionRandomVO;
import com.newzkl.platform.base.biz.store.model.vo.StoreGoodsRes;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@ExtendWith(MockitoExtension.class)
class WxappStoreGoodsControllerTest {

    @Mock
    private StoreGoodsService storeGoodsService;
    @Mock
    private StoreGoodsDomain storeGoodsDomain;
    @Mock
    private StoreGoodsTagService tagService;

    @InjectMocks
    private WxappStoreGoodsController controller;

    @Test
    void anonymousDistributionDetailPassesGoodsAndStore() throws Exception {
        DistributionGoodsDetailRes detail = new DistributionGoodsDetailRes();
        detail.setGoodsId(10L);
        detail.setStoreId(20L);
        detail.setGoodsName("商品名称");
        when(storeGoodsService.getDistributionGoodsDetail(20L, 10L, 99L)).thenReturn(detail);
        MockMvc mockMvc = MockMvcBuilders.standaloneSetup(controller).build();

        mockMvc.perform(get("/wxapi/distribution/getDistributionGoodsDetail")
                        .param("goodsId", "10")
                        .param("storeId", "20")
                        .param("activityId", "99"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.success").value(true))
                .andExpect(jsonPath("$.data.goodsId").value(10))
                .andExpect(jsonPath("$.data.storeId").value(20))
                .andExpect(jsonPath("$.data.goodsName").value("商品名称"));
        verify(storeGoodsService).getDistributionGoodsDetail(20L, 10L, 99L);
    }

    @Test
    void anonymousDistributionDetailAllowsMissingStore() throws Exception {
        when(storeGoodsService.getDistributionGoodsDetail(null, 10L, null)).thenReturn(new DistributionGoodsDetailRes());
        MockMvc mockMvc = MockMvcBuilders.standaloneSetup(controller).build();

        mockMvc.perform(get("/wxapi/distribution/getDistributionGoodsDetail").param("goodsId", "10"))
                .andExpect(status().isOk());
        verify(storeGoodsService).getDistributionGoodsDetail(null, 10L, null);
    }

    @Test
    void distributionDetailRejectsMissingGoodsId() throws Exception {
        MockMvc mockMvc = MockMvcBuilders.standaloneSetup(controller).build();

        mockMvc.perform(get("/wxapi/distribution/getDistributionGoodsDetail"))
                .andExpect(status().isBadRequest());
        verifyNoInteractions(storeGoodsService);
    }

    @Test
    void anonymousRandomDistributionListUsesDomain() throws Exception {
        DistributionRandomVO goods = new DistributionRandomVO();
        goods.setId(50L);
        goods.setName("随机商品");
        Page<DistributionRandomVO> page = new Page<>();
        page.setRecords(List.of(goods));
        when(storeGoodsDomain.randomSelectedGoodsPage(any())).thenReturn(page);
        MockMvc mockMvc = MockMvcBuilders.standaloneSetup(controller).build();

        mockMvc.perform(post("/wxapi/distribution/randomSelectedGoodsList")
                        .contentType("application/json")
                        .content("{}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.records[0].name").value("随机商品"));
        verify(storeGoodsDomain).randomSelectedGoodsPage(any(DistributionRandomQuery.class));
    }

    @Test
    void anonymousDistributionListKeepsRequestScopeAndFillsTags() throws Exception {
        StoreGoodsRes goods = new StoreGoodsRes();
        goods.setId(30L);
        Page<StoreGoodsRes> page = new Page<>();
        page.setRecords(List.of(goods));
        when(storeGoodsDomain.queryDistributions(any())).thenReturn(page);
        when(tagService.fill(page)).thenReturn(page);
        MockMvc mockMvc = MockMvcBuilders.standaloneSetup(controller).build();

        mockMvc.perform(post("/wxapi/distribution/queryDistributions")
                        .contentType("application/json")
                        .content("{\"channelId\":7,\"storeId\":20}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.records[0].id").value(30));

        ArgumentCaptor<StoreGoodsQuery> query = ArgumentCaptor.forClass(StoreGoodsQuery.class);
        verify(storeGoodsDomain).queryDistributions(query.capture());
        verify(tagService).fill(page);
        assertEquals(7L, query.getValue().getChannelId());
        assertEquals(List.of(20L), query.getValue().getStoreIds());
    }
}
