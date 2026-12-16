package com.newzkl.platform.plugin.openapi.infrastructure.adapt.api;

import com.newzkl.platform.base.biz.goods.application.goods.service.spu.SpuCategoryService;
import com.newzkl.platform.base.biz.goods.model.goods.query.spu.SpuCategoryQuery;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;

class GoodsApiCategoryTest {
    @Test
    void exposesPlatformAndCurrentChannelCategoriesOnly() {
        SpuCategoryService categories = mock(SpuCategoryService.class);
        var api = new GoodsApiImpl(null, null, null, categories, null, null, null, null);
        api.categoryList(7L, 0L);
        api.categoryList(7L, 11L);
        var query = ArgumentCaptor.forClass(SpuCategoryQuery.class);
        verify(categories, times(2)).categoryList(query.capture());
        assertNull(query.getAllValues().getFirst().getPid());
        assertEquals(11L, query.getValue().getPid());
        query.getAllValues().forEach(q -> assertEquals(List.of(0L, 7L), q.getAccountIdList()));
    }
}
