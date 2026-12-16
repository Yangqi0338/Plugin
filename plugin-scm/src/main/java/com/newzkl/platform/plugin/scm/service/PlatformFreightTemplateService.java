package com.newzkl.platform.plugin.scm.service;

import cn.hutool.core.collection.CollUtil;
import cn.hutool.core.util.StrUtil;
import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import com.newzkl.platform.base.biz.goods.infrastructure.dao.SpuDAO;
import com.newzkl.platform.base.biz.goods.infrastructure.entity.SpuDO;
import com.newzkl.platform.base.biz.order.infrastructure.dao.FreightTemplateDAO;
import com.newzkl.platform.base.biz.order.infrastructure.entity.FreightTemplateDO;
import com.newzkl.platform.base.common.core.model.enums.CommonEnum;
import com.newzkl.platform.base.common.core.model.exception.ThrowsException;
import com.newzkl.platform.base.common.core.utils.common.TransferUtils;
import com.newzkl.platform.base.common.ddd.facade.ApiSpuVO;
import com.newzkl.platform.base.common.ddd.model.constant.SpuErrorCode;
import com.newzkl.platform.base.common.ddd.model.enums.goods.SpuEnum;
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

    private final FreightTemplateDAO templates;
    private final SpuDAO spus;
    private final PlatformGateway gateway;

    /** 未配置模板时不绑定，已配置时只返回本地生成的主键。 */
    @Transactional(propagation = Propagation.MANDATORY)
    public Long localId(ApiSpuVO spu) {
        Long sourceId = spu.getFreightTemplateId();
        if (sourceId == null) {
            return null;
        }
        FreightTemplateDO local = snapshot(spu);
        FreightTemplateDO existing = templates.findPlatformTemplate(sourceId, false);
        if (existing != null) {
            return refresh(existing, local);
        }
        try {
            int rows = templates.insert(local);
            ThrowsException.isTrue(rows != 1 || local.getId() == null, SpuErrorCode.THIRD_PARTY_DATA_UNAVAILABLE);
            return local.getId();
        } catch (DuplicateKeyException conflict) {
            FreightTemplateDO winner = templates.findPlatformTemplate(sourceId, true);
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
            List<FreightTemplateDO> batch = templates.selectList(Wrappers.<FreightTemplateDO>lambdaQuery()
                    .isNotNull(FreightTemplateDO::getPlatformTemplateId)
                    .gt(FreightTemplateDO::getId, cursor)
                    .orderByAsc(FreightTemplateDO::getId).last("LIMIT " + BATCH_SIZE));
            if (batch.isEmpty()) {
                return;
            }
            reconcileBatch(batch);
            if (batch.size() < BATCH_SIZE) {
                return;
            }
            cursor = batch.getLast().getId();
        }
    }

    private void reconcileBatch(List<FreightTemplateDO> batch) {
        var pending = new HashMap<Long, FreightTemplateDO>();
        batch.forEach(template -> pending.put(template.getId(), template));
        List<SpuDO> products = spus.selectList(Wrappers.<SpuDO>lambdaQuery()
                .select(SpuDO::getFreightTemplateId, SpuDO::getOutSpuId)
                .eq(SpuDO::getChannelType, SpuEnum.ChannelType.OUT)
                .eq(SpuDO::getPlatformType, PlatformTypeEnum.LE_TAI)
                .in(SpuDO::getFreightTemplateId, pending.keySet())
                .isNotNull(SpuDO::getOutSpuId));
        for (SpuDO product : products) {
            FreightTemplateDO template = pending.get(product.getFreightTemplateId());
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
                if (!outId.equals(spu.getId()) || !template.getPlatformTemplateId().equals(spu.getFreightTemplateId())) {
                    continue;
                }
                refresh(template, snapshot(spu));
                pending.remove(template.getId());
            } catch (RuntimeException ex) {
                log.warn("运费模板校对失败，继续尝试其他关联商品 templateId={} outSpuId={}",
                        template.getId(), product.getOutSpuId(), ex);
            }
        }
    }

    private Long refresh(FreightTemplateDO existing, FreightTemplateDO latest) {
        if (TransferUtils.transfer(existing, FreightTemplateInfo.class)
                .equals(TransferUtils.transfer(latest, FreightTemplateInfo.class))) {
            return existing.getId();
        }
        // 并发插入失败后实体可能已分配主键。只更新原副本，JSON 非空值走实体序列化，已移除的规则显式清空。
        latest.setId(null);
        var update = Wrappers.<FreightTemplateDO>lambdaUpdate()
                .eq(FreightTemplateDO::getId, existing.getId())
                .eq(FreightTemplateDO::getPlatformTemplateId, latest.getPlatformTemplateId())
                .set(latest.getPricingManner() == null, FreightTemplateDO::getPricingManner, null)
                .set(latest.getIsGroupCalculate() == null, FreightTemplateDO::getIsGroupCalculate, null)
                .set(latest.getIsDefault() == null, FreightTemplateDO::getIsDefault, null)
                .set(latest.getIsFreePostCondition() == null, FreightTemplateDO::getIsFreePostCondition, null)
                .set(latest.getFreePostCondition() == null, FreightTemplateDO::getFreePostCondition, null)
                .set(latest.getRegionSpec() == null, FreightTemplateDO::getRegionSpec, null);
        ThrowsException.isTrue(templates.update(latest, update) != 1, SpuErrorCode.THIRD_PARTY_DATA_UNAVAILABLE);
        return existing.getId();
    }

    private FreightTemplateDO snapshot(ApiSpuVO spu) {
        Long sourceId = spu.getFreightTemplateId();
        FreightTemplateInfo info = spu.getFreightTemplate();
        ThrowsException.isTrue(sourceId <= 0 || info == null || StrUtil.isBlank(info.getName())
                || info.getFreePost() == null || (info.getFreePost() != CommonEnum.YesOrNo.YES
                && (info.getPricingManner() == null || CollUtil.isEmpty(info.getRegionSpec())))
                || (info.getIsFreePostCondition() == CommonEnum.YesOrNo.YES && (info.getFreePostCondition() == null
                || info.getFreePostCondition().getType() == null || info.getFreePostCondition().getValue() == null)),
                SpuErrorCode.THIRD_PARTY_DATA_UNAVAILABLE);
        FreightTemplateDO local = TransferUtils.transfer(info, FreightTemplateDO.class);
        local.setPlatformTemplateId(sourceId);
        return local;
    }
}
