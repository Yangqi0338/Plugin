package com.newzkl.platform.plugin.scm.infrastructure.adapt.repository;

import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import com.newzkl.platform.base.biz.goods.infrastructure.dao.SpuDAO;
import com.newzkl.platform.base.biz.goods.infrastructure.entity.SpuDO;
import com.newzkl.platform.base.biz.order.infrastructure.dao.FreightTemplateDAO;
import com.newzkl.platform.base.biz.order.infrastructure.entity.FreightTemplateDO;
import com.newzkl.platform.base.common.core.utils.common.TransferUtils;
import com.newzkl.platform.base.common.ddd.model.enums.goods.SpuEnum;
import com.newzkl.platform.base.common.ddd.model.enums.order.ThirdPartyOrderEnum.PlatformTypeEnum;
import com.newzkl.platform.base.common.ddd.model.vo.FreightTemplateInfo;
import lombok.RequiredArgsConstructor;
import com.newzkl.platform.plugin.scm.domain.adapt.repository.PlatformFreightTemplateRepository;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Set;

/** 仅访问 SCM 本地副本，单个仓储操作只执行一次数据库读写。 */
@Repository
@RequiredArgsConstructor
public class PlatformFreightTemplateRepositoryImpl implements PlatformFreightTemplateRepository {
    private final FreightTemplateDAO templates;
    private final SpuDAO spus;

    @Override
    public Template findBySourceId(Long sourceId, boolean forUpdate) {
        return toTemplate(templates.findPlatformTemplate(sourceId, forUpdate));
    }

    @Override
    public Long insert(Long sourceId, FreightTemplateInfo rules) {
        FreightTemplateDO row = TransferUtils.transfer(rules, FreightTemplateDO.class);
        row.setPlatformTemplateId(sourceId);
        return templates.insert(row) == 1 ? row.getId() : null;
    }

    @Override
    public boolean replaceRules(Long id, Long sourceId, FreightTemplateInfo rules) {
        FreightTemplateDO latest = TransferUtils.transfer(rules, FreightTemplateDO.class);
        // 以本地 ID 和上游 ID 双重定位，显式清空快照中已移除的规则。
        var update = Wrappers.<FreightTemplateDO>lambdaUpdate()
                .eq(FreightTemplateDO::getId, id)
                .eq(FreightTemplateDO::getPlatformTemplateId, sourceId)
                .set(latest.getPricingManner() == null, FreightTemplateDO::getPricingManner, null)
                .set(latest.getIsGroupCalculate() == null, FreightTemplateDO::getIsGroupCalculate, null)
                .set(latest.getIsDefault() == null, FreightTemplateDO::getIsDefault, null)
                .set(latest.getIsFreePostCondition() == null, FreightTemplateDO::getIsFreePostCondition, null)
                .set(latest.getFreePostCondition() == null, FreightTemplateDO::getFreePostCondition, null)
                .set(latest.getRegionSpec() == null, FreightTemplateDO::getRegionSpec, null);
        return templates.update(latest, update) == 1;
    }

    @Override
    public List<Template> listAfter(long cursor, int limit) {
        return templates.selectList(Wrappers.<FreightTemplateDO>lambdaQuery()
                .isNotNull(FreightTemplateDO::getPlatformTemplateId)
                .gt(FreightTemplateDO::getId, cursor)
                .orderByAsc(FreightTemplateDO::getId).last("LIMIT " + limit))
                .stream().map(this::toTemplate).toList();
    }

    @Override
    public List<Product> listProducts(Set<Long> templateIds) {
        if (templateIds.isEmpty()) {
            return List.of();
        }
        return spus.selectList(Wrappers.<SpuDO>lambdaQuery()
                .select(SpuDO::getFreightTemplateId, SpuDO::getOutSpuId)
                .eq(SpuDO::getChannelType, SpuEnum.ChannelType.OUT)
                .eq(SpuDO::getPlatformType, PlatformTypeEnum.LE_TAI)
                .in(SpuDO::getFreightTemplateId, templateIds)
                .isNotNull(SpuDO::getOutSpuId)).stream()
                .map(row -> new Product(row.getFreightTemplateId(), row.getOutSpuId())).toList();
    }

    private Template toTemplate(FreightTemplateDO row) {
        return row == null ? null : new Template(row.getId(), row.getPlatformTemplateId(),
                TransferUtils.transfer(row, FreightTemplateInfo.class));
    }
}
