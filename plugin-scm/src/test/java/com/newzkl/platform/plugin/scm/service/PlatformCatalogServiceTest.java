package com.newzkl.platform.plugin.scm.service;

import com.newzkl.platform.base.biz.goods.infrastructure.adapt.repository.BrandRepositoryImpl;
import com.newzkl.platform.base.biz.goods.infrastructure.adapt.repository.SpuCategoryRepositoryImpl;
import com.newzkl.platform.base.biz.goods.infrastructure.dao.BrandDAO;
import com.newzkl.platform.base.biz.goods.infrastructure.dao.SpuCategoryDAO;
import com.newzkl.platform.base.biz.goods.infrastructure.entity.BrandDO;
import com.newzkl.platform.base.biz.goods.infrastructure.entity.SpuCategoryDO;
import com.newzkl.platform.base.biz.goods.model.goods.dto.spu.SpuDTO;
import com.newzkl.platform.base.biz.goods.model.pallet.PalletBrand;
import com.newzkl.platform.base.common.core.model.enums.CommonEnum.YesOrNo;
import com.newzkl.platform.base.common.core.model.exception.BusinessException;
import com.newzkl.platform.base.common.ddd.facade.ApiCategoryVO;
import com.newzkl.platform.base.common.ddd.facade.ApiSpuVO;
import com.newzkl.platform.plugin.scm.gateway.PlatformGateway;
import org.junit.jupiter.api.Test;
import java.util.List;
import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

class PlatformCatalogServiceTest {
    private final PlatformGateway gateway = mock(PlatformGateway.class);
    private final SpuCategoryDAO categories = mock(SpuCategoryDAO.class);
    private final BrandDAO brands = mock(BrandDAO.class);
    private final PlatformCatalogService catalog = new PlatformCatalogService(
            gateway, new SpuCategoryRepositoryImpl(categories), new BrandRepositoryImpl(brands));

    @Test
    void importsAncestorsAndBoundBrandBeforeSaving() {
        var source = new ApiSpuVO();
        source.setCategoryId(2L);
        source.setBrandId(8L);
        var local = new SpuDTO();
        var brand = new PalletBrand();
        brand.setBrandId("8");
        brand.setBrandName("茶");
        brand.setCategoryIdList(List.of(2L, 99L));
        when(gateway.getBrands(any())).thenReturn(List.of(brand));
        when(gateway.getCategoryList(any())).thenReturn(List.of(node(2, 1), node(1, 0)));
        when(categories.insert(any(SpuCategoryDO.class))).thenReturn(1);
        when(brands.insert(any(BrandDO.class))).thenReturn(1);
        catalog.bind(source, local);
        assertEquals(2L, local.getCategoryId());
        assertEquals(8L, local.getBrandId());
        verify(categories).insert(argThat((SpuCategoryDO c) -> Long.valueOf(0L).equals(c.getCreatorId()) && c.getId() == 2 && "0,1,".equals(c.getPidList()) && c.getLevel() == 2));
        verify(brands).insert(argThat((BrandDO b) -> Long.valueOf(0L).equals(b.getCreatorId()) && b.getId() == 8 && b.getCategoryIdList().equals(List.of(2L))));
    }

    @Test
    void refusesCyclesAndLocalIdConflicts() {
        when(gateway.getCategoryList(any())).thenReturn(List.of(node(1, 2), node(2, 1)));
        assertThrows(BusinessException.class, catalog::refreshCategories);
        var existing = new SpuCategoryDO();
        existing.setId(1L);
        when(categories.selectList(any())).thenReturn(List.of(existing));
        when(gateway.getCategoryList(any())).thenReturn(List.of(node(1, 0)));
        assertThrows(BusinessException.class, catalog::refreshCategories);
        verify(categories, never()).updateById(any(SpuCategoryDO.class));
    }

    @Test
    void refreshesDisabledCategoryWithoutDeletingHistory() {
        var existing = new SpuCategoryDO();
        existing.setId(1L);
        existing.setCreatorId(0L);
        when(categories.selectList(any())).thenReturn(List.of(existing));
        var next = node(1, 0);
        next.setIsEnabled(YesOrNo.NO);
        when(gateway.getCategoryList(any())).thenReturn(List.of(next));
        when(categories.updateById(any(SpuCategoryDO.class))).thenReturn(1);
        catalog.refreshCategories();
        verify(categories).updateById(argThat((SpuCategoryDO c) -> c.getIsEnabled() == YesOrNo.NO && "新分类".equals(c.getName())));
    }

    @Test
    void usesExistingImportsWithoutPullingTheTreeAgain() {
        var category = new SpuCategoryDO();
        category.setCreatorId(0L);
        category.setIsEnabled(YesOrNo.YES);
        var brand = new BrandDO();
        brand.setCreatorId(0L);
        when(categories.selectById(2L)).thenReturn(category);
        when(brands.selectById(8L)).thenReturn(brand);
        var source = new ApiSpuVO();
        source.setCategoryId(2L);
        source.setBrandId(8L);
        var local = new SpuDTO();
        catalog.bind(source, local);
        assertEquals(2L, local.getCategoryId());
        assertEquals(8L, local.getBrandId());
        verifyNoInteractions(gateway);
    }

    @Test
    void emptySnapshotNeverDisablesLocalRows() {
        when(gateway.getCategoryList(any())).thenReturn(List.of());
        assertThrows(BusinessException.class, catalog::refreshCategories);
        verifyNoInteractions(categories, brands);
    }

    @Test
    void protectsLocalBrandWithSameId() {
        var source = new ApiSpuVO();
        source.setBrandId(8L);
        var local = new BrandDO();
        local.setCreatorId(42L);
        when(brands.selectById(8L)).thenReturn(local);
        assertThrows(BusinessException.class, () -> catalog.bind(source, new SpuDTO()));
        verifyNoInteractions(gateway);
        verify(brands, never()).updateById(any(BrandDO.class));
    }

    @Test
    void disablesMissingImportAndSkipsUnchangedCategory() {
        var existing = new SpuCategoryDO();
        existing.setId(1L);
        existing.setCreatorId(0L);
        existing.setName("新分类");
        existing.setPid(0L);
        existing.setPidList("0,");
        existing.setLevel(1);
        existing.setIdx(0);
        existing.setIsEnabled(YesOrNo.YES);
        var missing = new SpuCategoryDO();
        missing.setId(2L);
        missing.setCreatorId(0L);
        when(categories.selectList(any())).thenReturn(List.of(existing, missing));
        when(categories.updateById(any(SpuCategoryDO.class))).thenReturn(1);
        when(gateway.getCategoryList(any())).thenReturn(List.of(node(1, 0)));
        catalog.refreshCategories();
        verify(categories).updateById(argThat((SpuCategoryDO c) -> c.getId() == 2 && c.getIsEnabled() == YesOrNo.NO));
        verify(categories, times(1)).updateById(any(SpuCategoryDO.class));
    }

    private ApiCategoryVO node(long id, long pid) {
        var node = new ApiCategoryVO();
        node.setId(id);
        node.setPid(pid);
        node.setName("新分类");
        node.setIsEnabled(YesOrNo.YES);
        return node;
    }
}
