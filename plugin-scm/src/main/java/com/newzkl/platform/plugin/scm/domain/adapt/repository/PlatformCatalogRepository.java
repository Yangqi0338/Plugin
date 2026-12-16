package com.newzkl.platform.plugin.scm.domain.adapt.repository;

import com.newzkl.platform.base.common.core.model.enums.CommonEnum.YesOrNo;

import java.util.List;
import java.util.Set;

/** 平台分类和品牌的本地镜像。读取时保留来源标记，以识别同 ID 的本地数据。 */
public interface PlatformCatalogRepository {
    record Category(Long id, boolean mirror, Long pid, String pidList, Integer level, String name,
                    String img, String desc, Integer idx, YesOrNo enabled) {}

    record Brand(Long id, boolean mirror, String name, String logo, List<Long> categoryIds) {}

    Category findCategory(Long id);

    /** 同时读取快照中涉及的本地记录和全部历史镜像。 */
    List<Category> listCategoriesForRefresh(Set<Long> ids);

    boolean insertCategory(Category category);

    boolean updateCategory(Category category);

    boolean disableCategory(Long id);

    Brand findBrand(Long id);

    List<Long> listMirrorBrandIds();

    boolean insertBrand(Brand brand);

    boolean updateBrand(Brand brand);
}
