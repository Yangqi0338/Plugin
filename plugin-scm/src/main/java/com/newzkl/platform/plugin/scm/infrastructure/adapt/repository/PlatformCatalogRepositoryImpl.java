package com.newzkl.platform.plugin.scm.infrastructure.adapt.repository;

import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import com.newzkl.platform.base.biz.goods.infrastructure.dao.BrandDAO;
import com.newzkl.platform.base.biz.goods.infrastructure.dao.SpuCategoryDAO;
import com.newzkl.platform.base.biz.goods.infrastructure.entity.BrandDO;
import com.newzkl.platform.base.biz.goods.infrastructure.entity.SpuCategoryDO;
import com.newzkl.platform.base.common.core.model.enums.CommonEnum.YesOrNo;
import com.newzkl.platform.plugin.scm.domain.adapt.repository.PlatformCatalogRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Set;

@Repository
@RequiredArgsConstructor
public class PlatformCatalogRepositoryImpl implements PlatformCatalogRepository {
    private final SpuCategoryDAO categories;
    private final BrandDAO brands;

    @Override
    public Category findCategory(Long id) {
        var row = categories.selectById(id);
        return row == null ? null : category(row);
    }

    @Override
    public List<Category> listCategoriesForRefresh(Set<Long> ids) {
        return categories.selectList(Wrappers.<SpuCategoryDO>lambdaQuery()
                        .in(SpuCategoryDO::getId, ids).or().eq(SpuCategoryDO::getPlatformMirror, true))
                .stream().map(PlatformCatalogRepositoryImpl::category).toList();
    }

    @Override
    public boolean insertCategory(Category category) {
        return categories.insert(categoryRow(category)) == 1;
    }

    @Override
    public boolean updateCategory(Category category) {
        return categories.updateById(categoryRow(category)) == 1;
    }

    @Override
    public boolean disableCategory(Long id) {
        var row = new SpuCategoryDO();
        row.setId(id);
        row.setIsEnabled(YesOrNo.NO);
        return categories.updateById(row) == 1;
    }

    @Override
    public Brand findBrand(Long id) {
        var row = brands.selectById(id);
        return row == null ? null : new Brand(row.getId(), Boolean.TRUE.equals(row.getPlatformMirror()),
                row.getName(), row.getLogo(), row.getCategoryIdList());
    }

    @Override
    public List<Long> listMirrorBrandIds() {
        return brands.selectList(Wrappers.<BrandDO>lambdaQuery().select(BrandDO::getId)
                        .eq(BrandDO::getPlatformMirror, true).orderByAsc(BrandDO::getId))
                .stream().map(BrandDO::getId).toList();
    }

    @Override
    public boolean insertBrand(Brand brand) {
        return brands.insert(brandRow(brand)) == 1;
    }

    @Override
    public boolean updateBrand(Brand brand) {
        return brands.updateById(brandRow(brand)) == 1;
    }

    private static Category category(SpuCategoryDO row) {
        return new Category(row.getId(), Boolean.TRUE.equals(row.getPlatformMirror()), row.getPid(),
                row.getPidList(), row.getLevel(), row.getName(), row.getImg(), row.getDesc(), row.getIdx(), row.getIsEnabled());
    }

    private static SpuCategoryDO categoryRow(Category category) {
        var row = new SpuCategoryDO();
        row.setId(category.id());
        row.setAccountId(0L);
        row.setPlatformMirror(category.mirror());
        row.setPid(category.pid());
        row.setPidList(category.pidList());
        row.setLevel(category.level());
        row.setName(category.name());
        row.setImg(category.img());
        row.setDesc(category.desc());
        row.setIdx(category.idx());
        row.setIsEnabled(category.enabled());
        return row;
    }

    private static BrandDO brandRow(Brand brand) {
        var row = new BrandDO();
        row.setId(brand.id());
        row.setAccountId(0L);
        row.setPlatformMirror(brand.mirror());
        row.setName(brand.name());
        row.setLogo(brand.logo());
        row.setCategoryIdList(brand.categoryIds());
        return row;
    }
}
