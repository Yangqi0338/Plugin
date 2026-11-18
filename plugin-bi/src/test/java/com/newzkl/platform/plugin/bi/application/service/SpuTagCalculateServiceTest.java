package com.newzkl.platform.plugin.bi.application.service;

import com.newzkl.platform.base.biz.goods.facade.model.GoodsTagMaintainItem;
import com.newzkl.platform.base.biz.goods.facade.model.SpuTagCodeVO;
import com.newzkl.platform.plugin.bi.domain.adapt.api.GoodsTagStatApi;
import com.newzkl.platform.plugin.bi.domain.adapt.api.SpuTagCategoryApi;
import com.newzkl.platform.plugin.bi.domain.adapt.repository.SpuTagOrderFactRepository;
import com.newzkl.platform.plugin.bi.domain.tag.SpuTagStatDomain;
import com.newzkl.platform.plugin.bi.model.dto.tag.SpuTagMetricRow;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.List;
import java.util.Map;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class SpuTagCalculateServiceTest {
    @Mock
    private SpuTagOrderFactRepository factRepository;
    @Mock
    private SpuTagCategoryApi categoryApi;
    @Mock
    private SpuTagStatDomain statDomain;
    @Mock
    private GoodsTagStatApi goodsTagStatApi;

    @Test
    void writesHitsAndRemovesStaleTag() {
        when(factRepository.aggregate(any(), any())).thenReturn(List.of(row(1L, 200, 2), row(2L, 60, 1)));
        when(categoryApi.categoryBySpuIds(any())).thenReturn(Map.of(1L, 10L, 2L, 10L));
        when(statDomain.hotSale(any(), any(), anyInt(), anyInt())).thenReturn(Set.of(1L));
        when(statDomain.lowAfterSales(any(), any(), anyInt(), any())).thenReturn(Set.of(2L));
        when(goodsTagStatApi.persisted(anyList())).thenReturn(List.of(new SpuTagCodeVO(9L, "HOT_SALE")));

        service().calculate();

        @SuppressWarnings("unchecked")
        ArgumentCaptor<List<GoodsTagMaintainItem>> captor = ArgumentCaptor.forClass(List.class);
        verify(goodsTagStatApi, times(2)).maintain(captor.capture());
        List<GoodsTagMaintainItem> hot = captor.getAllValues().get(0);
        assertTrue(hot.stream().anyMatch(item -> item.getSpuId() == 1L && Boolean.TRUE.equals(item.getHit())));
        assertTrue(hot.stream().anyMatch(item -> item.getSpuId() == 9L && Boolean.FALSE.equals(item.getHit())));
        List<GoodsTagMaintainItem> low = captor.getAllValues().get(1);
        assertTrue(low.stream().anyMatch(item -> item.getSpuId() == 2L && Boolean.TRUE.equals(item.getHit())));
    }

    @Test
    void categoryFailureWritesNothing() {
        when(factRepository.aggregate(any(), any())).thenReturn(List.of(row(1L, 200, 0)));
        when(categoryApi.categoryBySpuIds(any())).thenThrow(new IllegalStateException("db down"));

        assertThrows(IllegalStateException.class, () -> service().calculate());
        verifyNoInteractions(goodsTagStatApi);
    }

    private SpuTagCalculateService service() {
        return new SpuTagCalculateService(factRepository, categoryApi, statDomain, goodsTagStatApi);
    }

    private SpuTagMetricRow row(Long spuId, long pay, long afterSale) {
        SpuTagMetricRow row = new SpuTagMetricRow();
        row.setSpuId(spuId);
        row.setPayOrderCount(pay);
        row.setAfterSaleOrderCount(afterSale);
        return row;
    }
}
