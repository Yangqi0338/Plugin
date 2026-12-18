package com.newzkl.platform.plugin.scm.service;

import cn.hutool.core.collection.CollUtil;
import cn.hutool.core.util.StrUtil;
import com.newzkl.platform.base.biz.goods.domain.spu.repository.SpuRepository;
import com.newzkl.platform.base.biz.order.domain.freight.repository.FreightTemplateRepository;
import com.newzkl.platform.base.biz.order.domain.freight.repository.FreightTemplateRepository.PlatformTemplate;
import com.newzkl.platform.base.common.core.model.enums.CommonEnum;
import com.newzkl.platform.base.common.core.model.exception.ThrowsException;
import com.newzkl.platform.base.common.ddd.facade.ApiSpuVO;
import com.newzkl.platform.base.common.ddd.model.constant.SpuErrorCode;
import com.newzkl.platform.base.common.ddd.model.enums.order.ThirdPartyOrderEnum.PlatformTypeEnum;
import com.newzkl.platform.base.common.ddd.model.vo.FreightTemplateInfo;
import com.newzkl.platform.plugin.scm.gateway.PlatformGateway;
import lombok.extern.slf4j.Slf4j;
import lombok.RequiredArgsConstructor;
import org.springframework.dao.DuplicateKeyException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

import java.util.HashMap;
import java.util.List;

/** P 侧运费模板随选品事务落库，同一来源的多个商品共用一份本地副本。 */
@Slf4j
@Service
@RequiredArgsConstructor
public class PlatformFreightTemplateService {

    private static final int BATCH_SIZE = 100;

    private final FreightTemplateRepository templates;
    private final SpuRepository spus;
    private final PlatformGateway gateway;

    /** 未配置模板时不绑定，已配置时只返回本地生成的主键。 */
    @Transactional(propagation = Propagation.MANDATORY)
    public Long localId(ApiSpuVO spu) {
        Long sourceId = spu.getFreightTemplateId();
        if (sourceId == null) {
            return null;
        }
        FreightTemplateInfo local = snapshot(spu);
        PlatformTemplate existing = templates.findPlatformTemplate(sourceId, false);
        if (existing != null) {
            return refresh(existing, local);
        }
        try {
            Long id = templates.insertPlatformTemplate(sourceId, local);
            ThrowsException.isTrue(id == null, SpuErrorCode.THIRD_PARTY_DATA_UNAVAILABLE);
            return id;
        } catch (DuplicateKeyException conflict) {
            PlatformTemplate winner = templates.findPlatformTemplate(sourceId, true);
            if (winner == null) {
                throw conflict;
            }
            return refresh(winner, local);
        }
    }

    /** 按本地主键分页，仅校对已有副本。远程请求不占用选品事务。 */
    public void reconcile() {
        long cursor = 0L;
        while (true) {
            List<PlatformTemplate> batch = templates.listPlatformTemplatesAfter(cursor, BATCH_SIZE);
            if (batch.isEmpty()) {
                return;
            }
            reconcileBatch(batch);
            if (batch.size() < BATCH_SIZE) {
                return;
            }
            cursor = batch.getLast().id();
        }
    }

    private void reconcileBatch(List<PlatformTemplate> batch) {
        var pending = new HashMap<Long, PlatformTemplate>();
        batch.forEach(template -> pending.put(template.id(), template));
        for (var product : spus.listByFreightTemplateIds(pending.keySet(), PlatformTypeEnum.LE_TAI)) {
            PlatformTemplate template = pending.get(product.getFreightTemplateId());
            if (template == null) {
                continue;
            }
            try {
                Long outId = Long.valueOf(product.getOutSpuId());
                // P 按认证渠道过滤货盘，choose 进一步确认当前渠道仍有采购关系。
                var detail = gateway.getSpuDetail(outId);
                if (detail == null || !Boolean.TRUE.equals(detail.getChoose()) || detail.getSpu() == null) {
                    continue;
                }
                ApiSpuVO spu = detail.getSpu();
                if (!outId.equals(spu.getId()) || !template.sourceId().equals(spu.getFreightTemplateId())) {
                    continue;
                }
                refresh(template, snapshot(spu));
                pending.remove(template.id());
            } catch (RuntimeException ex) {
                log.warn("运费模板校对失败，继续尝试其他关联商品 templateId={} outSpuId={}",
                        template.id(), product.getOutSpuId(), ex);
            }
        }
    }

    private Long refresh(PlatformTemplate existing, FreightTemplateInfo latest) {
        if (!existing.rules().equals(latest)) {
            ThrowsException.isFalse(templates.replacePlatformRules(existing.id(), existing.sourceId(), latest),
                    SpuErrorCode.THIRD_PARTY_DATA_UNAVAILABLE);
        }
        return existing.id();
    }

    private FreightTemplateInfo snapshot(ApiSpuVO spu) {
        Long sourceId = spu.getFreightTemplateId();
        FreightTemplateInfo info = spu.getFreightTemplate();
        ThrowsException.isTrue(sourceId <= 0 || info == null || StrUtil.isBlank(info.getName())
                || info.getFreePost() == null || (info.getFreePost() != CommonEnum.YesOrNo.YES
                && (info.getPricingManner() == null || CollUtil.isEmpty(info.getRegionSpec())))
                || (info.getIsFreePostCondition() == CommonEnum.YesOrNo.YES && (info.getFreePostCondition() == null
                || info.getFreePostCondition().getType() == null || info.getFreePostCondition().getValue() == null)),
                SpuErrorCode.THIRD_PARTY_DATA_UNAVAILABLE);
        return info;
    }
}
