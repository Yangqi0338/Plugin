package com.newzkl.platform.plugin.ruleTemplate.domain.service.impl;

import com.newzkl.platform.base.common.core.model.exception.ThrowsException;
import cn.hutool.core.collection.CollUtil;
import cn.hutool.core.util.StrUtil;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.newzkl.platform.base.common.core.model.enums.CommonEnum;
import com.newzkl.platform.base.common.core.model.exception.BaseErrorCode;
import com.newzkl.platform.base.common.core.model.exception.PlatformException;
import com.newzkl.platform.base.common.core.utils.common.IgnoreStrJoiner;
import com.newzkl.platform.base.common.core.utils.common.TransferUtils;
import com.newzkl.platform.base.common.ddd.model.auth.SecurityUtils;
import com.newzkl.platform.base.common.ddd.model.enums.audit.AuditEnum;
import com.newzkl.platform.base.common.ddd.model.enums.store.StoreStyleEnum;
import com.newzkl.platform.plugin.ruleTemplate.model.enums.StoreStyleTemplateEnum;
import com.newzkl.platform.plugin.ruleTemplate.domain.repository.StoreStyleTemplateRepository;
import com.newzkl.platform.plugin.ruleTemplate.domain.adapt.api.StoreApi;
import com.newzkl.platform.plugin.ruleTemplate.domain.adapt.api.LocalMessageApi;
import com.newzkl.platform.plugin.ruleTemplate.model.event.TemplateCreatedEvent;
import com.newzkl.platform.plugin.ruleTemplate.domain.repository.StyleRepository;
import com.newzkl.platform.plugin.ruleTemplate.domain.service.StoreStyleTemplateDomain;
import com.newzkl.platform.plugin.ruleTemplate.domain.service.StyleDomain;
import com.newzkl.platform.plugin.ruleTemplate.model.entity.StoreStyleTemplateDTO;
import com.newzkl.platform.plugin.ruleTemplate.model.entity.StyleDTO;
import com.newzkl.platform.plugin.ruleTemplate.model.query.StoreStyleTemplateQuery;
import com.newzkl.platform.plugin.ruleTemplate.model.query.StyleQuery;
import com.newzkl.platform.plugin.ruleTemplate.model.req.ApplyModelShopReq;
import com.newzkl.platform.plugin.ruleTemplate.model.req.AuditModelShopReq;
import com.newzkl.platform.plugin.ruleTemplate.model.req.StoreStyleTemplateReq;
import com.newzkl.platform.plugin.ruleTemplate.model.res.StoreStyleTemplateRes;
import com.newzkl.platform.plugin.ruleTemplate.model.res.StyleInfo;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.*;
import java.util.stream.Collectors;

/**
 * 门店样式模板领域服务
 *
 * <p>维护模板及样式的完整关联，管理个人模板复制与样板模板审核
 */
@Service
@RequiredArgsConstructor
public class StoreStyleTemplateDomainImpl implements StoreStyleTemplateDomain {

    /**
     * 样式模板持久化端口
     */
    private final StoreStyleTemplateRepository templateRepository;
    /**
     * 模板内样式持久化端口
     */
    private final StyleRepository styleRepository;
    private final StyleDomain styleDomain;
    private final StoreApi storeApi;
    /**
     * 模板统计事件端口
     */
    private final LocalMessageApi localMessageApi;

    /**
     * {@inheritDoc}
     */
    @Override
    @Transactional(rollbackFor = Exception.class)
    public StoreStyleTemplateDTO create(StoreStyleTemplateReq req) {
        Objects.requireNonNull(req, "模板请求不能为空");
        // 先创建空模板，取得首页样式所需的模板ID
        StoreStyleTemplateDTO template = new StoreStyleTemplateDTO();

        // 检查当前登录账号
        ThrowsException.isTrue(SecurityUtils.getAccountId() == null, BaseErrorCode.PARAM, "当前账号不存在");

        // 模板按普通个人模板、启用态先落库
        template.setName(req.getName());
        template.setDescription(req.getDescription());
        template.setType(StoreStyleTemplateEnum.Type.NORMAL);
        template.setIsModelShop(CommonEnum.YesOrNo.NO);
        template.setState(StoreStyleTemplateEnum.State.ENABLE);
        template = templateRepository.save(template);

        // 创建独立首页，再将首页code回绑到模板及样式清单
        StyleDTO style = new StyleDTO();
        style.setTemplateCode(template.getCode());
        style.setName("首页");
        style.setPageType(StoreStyleEnum.PageType.HOME_PAGE);
        style.setState(StoreStyleEnum.State.ENABLE);
        style = styleRepository.create(style);

        // 检查首页样式是否生成编码
        ThrowsException.isTrue(StrUtil.isBlank(style.getCode()), BaseErrorCode.PARAM, "样式创建未返回编码");
        template.setStyleCode(style.getCode());
        template.setStyleCodeList(CollUtil.toList(style.getCode()));
        return templateRepository.save(template);
    }

    /**
     * {@inheritDoc}
     */
    @Override
    @Transactional(rollbackFor = Exception.class)
    public StoreStyleTemplateDTO useModelShop(StoreStyleTemplateReq req) {
        String modelShopCode = req.getModelShopCode();

        // 检查样板模板编码非空
        ThrowsException.isBlank(modelShopCode, "样板模板编码不能为空");

        // 检查样板模板存在且处于启用状态
        StoreStyleTemplateQuery query = new StoreStyleTemplateQuery();
        query.setCode(modelShopCode);
        query.setIsModelShop(CommonEnum.YesOrNo.YES);
        query.setState(StoreStyleTemplateEnum.State.ENABLE);

        StoreStyleTemplateDTO source = templateRepository.detail(query);
        ThrowsException.isTrue(source == null, BaseErrorCode.PARAM, "样板模板不存在或不可用");

        // 复制源模板为引用模板，名称与描述按请求覆盖
        StoreStyleTemplateDTO target = copyAgg(source, StoreStyleTemplateEnum.Type.REFERENCE);
        if (req.getName() != null) {
            target.setName(req.getName());
        }
        if (req.getDescription() != null) {
            target.setDescription(req.getDescription());
        }
        target = templateRepository.save(target);

        // 把样板店对应的商品同步到当前渠道门店
        Long sourceChannelId = source.getModelShopCreatorId() != null
                ? source.getModelShopCreatorId() : source.getCreatorId();
        List<Long> spuIds = resolveSpuIds(target, sourceChannelId);
        if (!spuIds.isEmpty()) {
            storeApi.syncStoreGoods(sourceChannelId, SecurityUtils.getAccountId(), spuIds);
        }

        // 发MQ累加源样板模板的被引用门店数
        localMessageApi.publishTemplateCreated(
                new TemplateCreatedEvent(target.getId(), source.getId(), target.getType()));
        return target;
    }

    /**
     * 汇总模板内全部样式对应的商品SPU集合
     *
     * <p>优先取样式保存的SPU集合; 历史样式按样板店渠道商把商品清单兜底解析为SPU</p>
     *
     * @param template            模板
     * @param modelShopChannelId 样板店所属渠道商账号ID
     * @return 去重后的SPU集合, 无商品时为空列表
     */
    private List<Long> resolveSpuIds(StoreStyleTemplateDTO template, Long modelShopChannelId) {
        Set<Long> spuIds = new LinkedHashSet<>();
        List<Long> legacyGoodsIds = new ArrayList<>();
        for (String styleCode : template.getStyleCodeList()) {
            StyleDTO style = styleRepository.detail(styleCode);
            if (style == null) {
                continue;
            }
            if (CollUtil.isNotEmpty(style.getSpuIdList())) {
                spuIds.addAll(style.getSpuIdList());
            } else if (CollUtil.isNotEmpty(style.getGoodsIdList())) {
                legacyGoodsIds.addAll(style.getGoodsIdList());
            }
        }
        if (CollUtil.isNotEmpty(legacyGoodsIds) && modelShopChannelId != null) {
            spuIds.addAll(storeApi.spuIdsByGoodsIds(modelShopChannelId, legacyGoodsIds));
        }
        return new ArrayList<>(spuIds);
    }

    /**
     * {@inheritDoc}
     */
    @Override
    @Transactional(rollbackFor = Exception.class)
    public StoreStyleTemplateDTO applyModelShop(ApplyModelShopReq req) {
        StoreStyleTemplateDTO source = detail(req.getTemplateCode());

        // 以样板店类型复制一份快照模板
        StoreStyleTemplateDTO snapshot = copyAgg(source, StoreStyleTemplateEnum.Type.MODEL_SHOP);
        if (req.getName() != null) {
            snapshot.setName(req.getName());
        }
        if (req.getDescription() != null) {
            snapshot.setDescription(req.getDescription());
        }

        // 提交审核，审核通过后样板模板才对外可用
        snapshot.setAuditState(AuditEnum.State.AUDITING);
        snapshot.setState(StoreStyleTemplateEnum.State.AUDITING);
        return templateRepository.save(snapshot);
    }

    /**
     * {@inheritDoc}
     */
    @Override
    @Transactional(rollbackFor = Exception.class)
    public StoreStyleTemplateDTO copy(String code) {
        // 检查源模板存在且状态可复制
        StoreStyleTemplateDTO source = templateRepository.detail(code);
        ThrowsException.isNull(source, BaseErrorCode.NODATA, "样板模板记录不存在");
        ThrowsException.isTrue((source.getState() != StoreStyleTemplateEnum.State.ENABLE
                && source.getState() != StoreStyleTemplateEnum.State.DEFAULT), BaseErrorCode.PARAM, "仅能启用或禁用的模板");

        // 沿用源模板类型复制模板与样式
        StoreStyleTemplateDTO target = copyAgg(source, source.getType());

        // 复制样板模板时发MQ累加源模板的被引用门店数
        if (source.getType() == StoreStyleTemplateEnum.Type.MODEL_SHOP) {
            localMessageApi.publishTemplateCreated(new TemplateCreatedEvent(target.getId(), source.getId(), target.getType()));
        }
        return target;
    }

    /**
     * 完整复制样式模板
     *
     * <p>先校验源模板关联，再创建独立模板及样式，以旧 code 到新 code 映射重建首页和样式清单。
     *
     * @param source 待复制的源模板
     * @param type 新模板类型
     * @return 保存后的独立模板
     */
    private StoreStyleTemplateDTO copyAgg(StoreStyleTemplateDTO source,
                                          StoreStyleTemplateEnum.Type type) {
        // 查出源模板下的全部样式
        StyleQuery query = new StyleQuery();
        query.setTemplateCode(source.getCode());
        query.resetQueryList();
        List<StyleDTO> styles = styleRepository.page(query).getRecords();

        // 复制模板主体：清主键与审核信息，重置计数、首页绑定和模板类型
        StoreStyleTemplateDTO target = TransferUtils.transfer(source, StoreStyleTemplateDTO.class);
        target.clear();
        target.setCode(null);
        target.setType(type);
        target.setIsModelShop(type == StoreStyleTemplateEnum.Type.MODEL_SHOP
                ? CommonEnum.YesOrNo.YES : CommonEnum.YesOrNo.NO);
        target.setAuditState(null);
        target.setAuditInfo(null);
        target.setState(StoreStyleTemplateEnum.State.ENABLE);
        target.setModelShopCode(source.getCode());
        target.setModelShopCreatorId(source.getCreatorId());
        target.setStoreNum(0);
        target.setUseStoreNum(0);
        target.setStyleCode(null);
        target.setStyleCodeList(new ArrayList<>());
        target = templateRepository.save(target);

        // 检查模板落库是否返回主键
        ThrowsException.isTrue(target.getId() == null, BaseErrorCode.PARAM, "模板创建未返回ID");

        // 每个样式生成新code，商品清单亦创建独立集合
        List<String> styleCodeList = new ArrayList<>();
        for (StyleDTO original : styles) {
            StyleDTO copy = styleDomain.copy(original, target.getCode());
            String code = copy.getCode();

            // 检查复制出的样式是否生成独立编码
            ThrowsException.isTrue(StrUtil.isBlank(code), BaseErrorCode.PARAM, "复制样式必须生成独立编码");

            // 源模板的首页样式改绑到新code
            if (source.getStyleCode().equals(original.getCode())) {
                target.setStyleCode(code);
            }
            styleCodeList.add(code);
        }

        // 按源清单顺序回绑新 code，并保留源模板所选首页。
        target.setStyleCodeList(styleCodeList);
        return templateRepository.save(target);
    }

    /**
     * {@inheritDoc}
     */
    @Override
    @Transactional(rollbackFor = Exception.class)
    public void auditModelShop(AuditModelShopReq req) {
        // 检查模板处于待审核状态
        StoreStyleTemplateDTO template = templateRepository.detail(req.getCode());
        ThrowsException.isTrue(template.getAuditState() != AuditEnum.State.AUDITING
                || template.getState() != StoreStyleTemplateEnum.State.AUDITING, BaseErrorCode.PARAM, "仅待审核样板模板可审核");

        // 回填审核结果，审核通过则启用样板模板，否则禁用
        template.setAuditState(req.getAuditState());
        template.setAuditInfo(req.getAuditInfo());
        if (req.getAuditState() == AuditEnum.State.SUCCESS) {
            template.setState(StoreStyleTemplateEnum.State.ENABLE);
        } else {
            template.setState(StoreStyleTemplateEnum.State.DISABLE);
        }

        // 落库审核后的模板状态
        templateRepository.save(template);
    }

    /**
     * {@inheritDoc}
     */
    @Override
    public Page<StoreStyleTemplateRes> page(StoreStyleTemplateQuery query) {
        Page<StoreStyleTemplateDTO> page = templateRepository.page(query);
        return TransferUtils.transferPage(page, this::buildRes);
    }

    /**
     * {@inheritDoc}
     */
    @Override
    public StoreStyleTemplateDTO detail(String code) {
        return buildRes(templateRepository.detail(code));
    }

    public StoreStyleTemplateRes buildRes(StoreStyleTemplateDTO dto){
        StoreStyleTemplateRes res = TransferUtils.transfer(dto, StoreStyleTemplateRes.class);

        StyleQuery stylesQuery = new StyleQuery();
        stylesQuery.setTemplateCode(res.getCode());
        stylesQuery.resetQueryList();
        List<StyleInfo> styleList = TransferUtils.transfers(
                styleRepository.page(stylesQuery).getRecords(), StyleInfo.class);
        styleList.forEach(style -> style.setIsHome(CommonEnum.YesOrNo.getByBool(style.getCode().equals(res.getStyleCode()))));
        res.setStyleList(styleList);
        StyleDTO home = styleRepository.detail(res.getStyleCode());
        res.setPreviewImage(home == null ? null : home.getPreviewImage());
        return res;
    }

    /**
     * {@inheritDoc}
     */
    @Override
    @Transactional(rollbackFor = Exception.class)
    public void setDefault(String code) {
        // 检查模板当前不是默认模板
        StoreStyleTemplateDTO template = detail(code);
        ThrowsException.isTrue(template.getState() == StoreStyleTemplateEnum.State.DEFAULT, BaseErrorCode.PARAM, "模板已为默认");

        // 目标模板置为默认
        template.setState(StoreStyleTemplateEnum.State.DEFAULT);

        // 原默认模板降为启用态，保证默认模板唯一
        StoreStyleTemplateQuery query = new StoreStyleTemplateQuery();
        query.setFilter(CommonEnum.YesOrNo.NO);
        query.setState(StoreStyleTemplateEnum.State.DEFAULT);
        List<StoreStyleTemplateDTO> defaultTemplateList = templateRepository.page(query).getRecords();
        defaultTemplateList.forEach(detail-> {
            detail.setState(StoreStyleTemplateEnum.State.ENABLE);
        });
        defaultTemplateList.add(template);

        // 新默认模板与降级模板一起批量落库
        templateRepository.batchSave(defaultTemplateList);
    }

    /**
     * {@inheritDoc}
     */
    @Override
    @Transactional(rollbackFor = Exception.class)
    public void update(StoreStyleTemplateReq req) {
        // 检查模板可修改：非引用模板，且状态为启用、禁用或活跃
        StoreStyleTemplateDTO template = detail(req.getCode());
        ThrowsException.isTrue(template.getType() == StoreStyleTemplateEnum.Type.REFERENCE, BaseErrorCode.PARAM, "引用模板不可修改");
        ThrowsException.isTrue(template.getState() != StoreStyleTemplateEnum.State.ENABLE
                && template.getState() != StoreStyleTemplateEnum.State.DISABLE
                && template.getState() != StoreStyleTemplateEnum.State.ACTIVE, BaseErrorCode.PARAM, "错误的模板状态");

        // 记录原始状态
        StoreStyleTemplateEnum.State originalState = template.getState();

        // 更新模板名称、描述、导航配置与状态
        template.setName(req.getName());
        template.setDescription(req.getDescription());
        template.setNavConfig(req.getNavConfig());

        // 若修改发布的模板（state=ACTIVE），强制变为非活跃（state=DISABLE）
        // 用户需要重新发布才能生效，以保证内外部状态一致
        if (originalState == StoreStyleTemplateEnum.State.ACTIVE) {
            template.setState(StoreStyleTemplateEnum.State.DISABLE);
            // 同时降级绑定的样式状态
            StyleDTO home = styleRepository.detail(template.getStyleCode());
            if (home != null && home.getState() == StoreStyleEnum.State.ACTIVE) {
                home.setState(StoreStyleEnum.State.DISABLE);
                styleRepository.update(home);
            }
        } else {
            template.setState(req.getState());
        }

        // 保存模板信息与状态
        templateRepository.save(template);
    }

    /**
     * {@inheritDoc}
     */
    @Override
    @Transactional(rollbackFor = Exception.class)
    public void delete(String code) {
        // 检查模板状态允许删除：仅启用或禁用模板
        StoreStyleTemplateDTO template = detail(code);
        ThrowsException.isTrue(template.getState() != StoreStyleTemplateEnum.State.ENABLE
                && template.getState() != StoreStyleTemplateEnum.State.DISABLE, BaseErrorCode.PARAM, "仅启用或禁用模板可删除");

        // 先删模板内全部样式，再删模板本身
        StyleQuery query = new StyleQuery();
        query.setTemplateCode(template.getCode());
        styleRepository.delete(query);
        templateRepository.deleteByCode(code);
    }

}
