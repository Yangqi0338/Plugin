package com.newzkl.platform.plugin.scm.domain.adapt.repository;

import com.newzkl.platform.base.common.ddd.model.vo.FreightTemplateInfo;

import java.util.List;
import java.util.Set;

/** SCM 已导入运费模板及其商品引用。 */
public interface PlatformFreightTemplateRepository {
    record Template(Long id, Long sourceId, FreightTemplateInfo rules) {}
    record Product(Long templateId, String outSpuId) {}

    Template findBySourceId(Long sourceId, boolean forUpdate);

    Long insert(Long sourceId, FreightTemplateInfo rules);

    boolean replaceRules(Long id, Long sourceId, FreightTemplateInfo rules);

    List<Template> listAfter(long cursor, int limit);

    List<Product> listProducts(Set<Long> templateIds);
}
