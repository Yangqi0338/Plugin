package com.newzkl.platform.plugin.scm.spi;

import com.newzkl.platform.base.biz.goods.model.pallet.PalletCategoryQuery;
import com.newzkl.platform.base.common.ddd.facade.ApiCategoryVO;
import com.newzkl.platform.plugin.scm.gateway.PlatformGateway;
import org.junit.jupiter.api.Test;
import org.springframework.test.util.ReflectionTestUtils;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.argThat;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class PlatformPalletCategoryTest {
    private final PlatformGateway gateway = mock(PlatformGateway.class);
    private final PlatformGoodsStrategy strategy = new PlatformGoodsStrategy();

    PlatformPalletCategoryTest() {
        ReflectionTestUtils.setField(strategy, "platformGateway", gateway);
    }

    @Test
    void categoryTreeKeepsPlatformIdsAndNames() {
        when(gateway.getCategoryList(any())).thenReturn(List.of(category(12L, 11L, "红茶"), category(11L, 0L, "茶")));
        var tree = strategy.palletCategoryList(new PalletCategoryQuery());
        assertEquals(1, tree.size());
        assertEquals(11L, tree.getFirst().getId());
        assertEquals("红茶", tree.getFirst().getChildren().getFirst().getName());
        var item = strategy.getCategoryList().getFirst();
        assertEquals("12", item.getCategoryId());
        assertEquals("11", item.getParentId());
        assertEquals("红茶", item.getCategoryName());
    }

    @Test
    void queryingParentReturnsChildrenWithoutRequiringRoot() {
        when(gateway.getCategoryList(any())).thenReturn(List.of(category(12L, 11L, "红茶")));
        PalletCategoryQuery query = new PalletCategoryQuery();
        query.setPid(11L);
        assertEquals(12L, strategy.palletCategoryList(query).getFirst().getId());
        verify(gateway).getCategoryList(argThat(req -> Long.valueOf(11).equals(req.getPid())));
    }

    private ApiCategoryVO category(Long id, Long pid, String name) {
        ApiCategoryVO category = new ApiCategoryVO();
        category.setId(id);
        category.setPid(pid);
        category.setName(name);
        return category;
    }
}
