package com.newzkl.platform.plugin.ruleTemplate.domain.service.impl;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.newzkl.platform.base.common.core.model.exception.BaseErrorCode;
import com.newzkl.platform.base.common.core.model.exception.PlatformException;
import com.newzkl.platform.base.common.core.utils.common.TransferUtils;
import com.newzkl.platform.base.common.ddd.model.auth.SecurityUtils;
import com.newzkl.platform.base.common.ddd.model.enums.account.AccountEnum;
import com.newzkl.platform.base.common.ddd.model.enums.audit.AuditEnum;
import com.newzkl.platform.base.common.ddd.model.enums.store.StoreStyleEnum;
import com.newzkl.platform.plugin.ruleTemplate.model.enums.StoreStyleTemplateEnum;
import com.newzkl.platform.plugin.ruleTemplate.domain.repository.StoreStyleTemplateRepository;
import com.newzkl.platform.plugin.ruleTemplate.domain.adapt.api.LocalMessageApi;
import com.newzkl.platform.plugin.ruleTemplate.model.event.TemplateCreatedEvent;
import com.newzkl.platform.plugin.ruleTemplate.domain.repository.StyleRepository;
import com.newzkl.platform.plugin.ruleTemplate.domain.service.StoreStyleTemplateDomain;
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
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;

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
        if (req.getModelShopId() != null) {
            StoreStyleTemplateDTO source = detail(req.getModelShopId());
            if (source.getType() != StoreStyleTemplateEnum.Type.MODEL_SHOP
                    || source.getAuditState() != AuditEnum.State.SUCCESS
                    || (source.getState() != StoreStyleTemplateEnum.State.ENABLE
                    && source.getState() != StoreStyleTemplateEnum.State.DEFAULT)) {
                throw new PlatformException(BaseErrorCode.PARAM, "仅能复制审核通过且启用的样板模板");
            }
            StoreStyleTemplateDTO copy = copyAggregate(source, StoreStyleTemplateEnum.Type.REFERENCE, null);
            if (req.getModelShopName() != null) {
                copy.setModelShopName(req.getModelShopName());
            }
            if (req.getModelDescription() != null) {
                copy.setModelDescription(req.getModelDescription());
            }
            templateRepository.save(copy);
            localMessageApi.publishTemplateCreated(new TemplateCreatedEvent(copy.getId(), source.getId(), copy.getType()));
            return copy;
        }
        // 先创建空模板，取得首页样式所需的模板ID
        StoreStyleTemplateDTO template = new StoreStyleTemplateDTO();
        if (SecurityUtils.getAccountId() == null) {
            throw new PlatformException(BaseErrorCode.PARAM, "当前账号不存");
        }
        template.setModelShopName(req.getModelShopName());
        template.setModelDescription(req.getModelDescription());
        template.setType(StoreStyleTemplateEnum.Type.NORMAL);
        template.setState(StoreStyleTemplateEnum.State.ENABLE);
        template.setStyleCodeList(new ArrayList<>());
        template = templateRepository.save(template);
        if (template.getId() == null) {
            throw new PlatformException(BaseErrorCode.PARAM, "模板创建未返回ID");
        }

        // 创建独立首页，再将首页code回绑到模板及样式清单
        StyleDTO style = new StyleDTO();
        style.setTemplateId(template.getId());
        style.setName("首页");
        style.setPageType(StoreStyleEnum.PageType.HOME_PAGE);
        style.setState(StoreStyleEnum.State.ENABLE);
        style = styleRepository.create(style);
        if (style.getCode() == null || style.getCode().isBlank()) {
            throw new PlatformException(BaseErrorCode.PARAM, "样式创建未返回code");
        }
        template.setStyleCode(style.getCode());
        template.setStyleCodeList(new ArrayList<>(List.of(style.getCode())));
        return templateRepository.save(template);
    }

    /**
     * {@inheritDoc}
     */
    @Override
    @Transactional(rollbackFor = Exception.class)
    public StoreStyleTemplateDTO applyModelShop(ApplyModelShopReq req) {
        StoreStyleTemplateDTO source = detail(req.getTemplateId());
        StoreStyleTemplateDTO snapshot = copyAggregate(source, StoreStyleTemplateEnum.Type.MODEL_SHOP, AuditEnum.State.AUDITING);
        if (req.getModelShopName() != null) {
            snapshot.setModelShopName(req.getModelShopName());
        }
        if (req.getModelDescription() != null) {
            snapshot.setModelDescription(req.getModelDescription());
        }
        return templateRepository.save(snapshot);
    }

    /**
     * {@inheritDoc}
     */
    @Override
    @Transactional(rollbackFor = Exception.class)
    public StoreStyleTemplateDTO copy(Long templateId) {
        StoreStyleTemplateDTO source = detail(templateId);
        if (source.getType() == StoreStyleTemplateEnum.Type.MODEL_SHOP) {
            if (source.getAuditState() != AuditEnum.State.SUCCESS
                    || (source.getState() != StoreStyleTemplateEnum.State.ENABLE
                    && source.getState() != StoreStyleTemplateEnum.State.DEFAULT)) {
                throw new PlatformException(BaseErrorCode.PARAM, "仅能复制审核通过且启用的样板模板");
            }
        } else {
            detail(templateId);
        }
        StoreStyleTemplateDTO target = copyAggregate(source, StoreStyleTemplateEnum.Type.NORMAL, null);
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
     * @param auditState 新模板审核状态，普通模板可为空
     * @return 保存后的独立模板
     */
    private StoreStyleTemplateDTO copyAggregate(StoreStyleTemplateDTO source,
                                                StoreStyleTemplateEnum.Type type, AuditEnum.State auditState) {
        List<StyleDTO> sourceStyles = requireCompleteStyles(source);
        StoreStyleTemplateDTO target = TransferUtils.transfer(source, StoreStyleTemplateDTO.class);
        target.clear();
        if (SecurityUtils.getAccountId() == null) {
            throw new PlatformException(BaseErrorCode.PARAM, "当前账号不存");
        }
        target.setType(type);
        target.setAuditState(auditState);
        target.setAuditInfo(null);
        if (auditState == AuditEnum.State.AUDITING) {
            target.setState(StoreStyleTemplateEnum.State.AUDITING);
        } else {
            target.setState(StoreStyleTemplateEnum.State.ENABLE);
        }
        target.setModelShopId(source.getId());
        target.setModelShopCreatorId(source.getCreatorId());
        target.setStoreNum(0);
        target.setUseStoreNum(0);
        target.setStyleCode(null);
        target.setStyleCodeList(new ArrayList<>());
        target = templateRepository.save(target);
        if (target.getId() == null) {
            throw new PlatformException(BaseErrorCode.PARAM, "模板创建未返回ID");
        }

        // 每个样式生成新code，商品清单亦创建独立集合
        Map<String, String> mapping = new LinkedHashMap<>();
        for (StyleDTO original : sourceStyles) {
            StyleDTO copy = TransferUtils.transfer(original, StyleDTO.class);
            copy.clear();
            copy.setTemplateId(target.getId());
            copy.setCode(null);
            copy.setState(StoreStyleEnum.State.ENABLE);
            copy.setGoodsIdList(original.getGoodsIdList() == null
                    ? null
                    : new ArrayList<>(original.getGoodsIdList()));
            copy = styleRepository.create(copy);
            String code = copy.getCode();
            if (code == null || code.isBlank()
                    || source.getStyleCodeList().contains(code)
                    || mapping.containsValue(code)) {
                throw new PlatformException(BaseErrorCode.PARAM, "复制样式必须生成独立code");
            }
            mapping.put(original.getCode(), code);
        }
        // 按源清单顺序回绑新 code，并保留源模板所选首页。
        target.setStyleCode(mapping.get(source.getStyleCode()));
        target.setStyleCodeList(source.getStyleCodeList().stream()
                .map(mapping::get)
                .collect(java.util.stream.Collectors.toCollection(ArrayList::new)));
        return templateRepository.save(target);
    }

    /**
     * 获取关联完整的模板样式集合
     *
     * @param template 需要校验样式清单与首页的模板
     * @return 按模板清单顺序排列的样式集合
     */
    private List<StyleDTO> requireCompleteStyles(StoreStyleTemplateDTO template) {
        List<String> codes = template.getStyleCodeList();
        if (codes == null || codes.isEmpty()
                || codes.stream().anyMatch(code -> code == null || code.isBlank())
                || new HashSet<>(codes).size() != codes.size()
                || !codes.contains(template.getStyleCode())) {
            throw new PlatformException(BaseErrorCode.PARAM, "模板样式列表或首页关联不完整");
        }

        StyleQuery query = new StyleQuery();
        query.setTemplateId(template.getId());
        query.resetQueryList();
        List<StyleDTO> styles = styleRepository.page(query).getRecords();
        if (styles.size() != codes.size()) {
            throw new PlatformException(BaseErrorCode.PARAM, "模板样式列表与实际关联不一");
        }
        Map<String, StyleDTO> indexed = new HashMap<>();
        for (StyleDTO style : styles) {
            if (!Objects.equals(style.getTemplateId(), template.getId())
                    || indexed.put(style.getCode(), style) != null
                    || !codes.contains(style.getCode())) {
                throw new PlatformException(BaseErrorCode.PARAM, "模板含重复或跨模板样");
            }
        }
        StyleDTO home = indexed.get(template.getStyleCode());
        if (home == null || home.getPageType() != StoreStyleEnum.PageType.HOME_PAGE) {
            throw new PlatformException(BaseErrorCode.PARAM, "模板首页必须为HOME_PAGE");
        }
        return codes.stream().map(indexed::get).toList();
    }

    /**
     * {@inheritDoc}
     */
    @Override
    @Transactional(rollbackFor = Exception.class)
    public void auditModelShop(AuditModelShopReq req) {
        StoreStyleTemplateDTO template = detail(req.getId());
        if (template.getType() != StoreStyleTemplateEnum.Type.MODEL_SHOP
                || template.getAuditState() != AuditEnum.State.AUDITING
                || template.getState() != StoreStyleTemplateEnum.State.AUDITING) {
            throw new PlatformException(BaseErrorCode.PARAM, "仅待审核样板模板可审");
        }
        if (req.getAuditState() != AuditEnum.State.SUCCESS && req.getAuditState() != AuditEnum.State.FAIL) {
            throw new PlatformException(BaseErrorCode.PARAM, "审核结果须为通过或拒");
        }
        template.setAuditState(req.getAuditState());
        template.setAuditInfo(req.getAuditInfo());
        if (req.getAuditState() == AuditEnum.State.SUCCESS) {
            template.setState(StoreStyleTemplateEnum.State.ENABLE);
        } else {
            template.setState(StoreStyleTemplateEnum.State.DISABLE);
        }
        templateRepository.save(template);
    }

    /**
     * {@inheritDoc}
     */
    @Override
    public Page<StoreStyleTemplateRes> page(StoreStyleTemplateQuery query) {
        if (query.getType() != StoreStyleTemplateEnum.Type.MODEL_SHOP) {
            query.setCreatorId(SecurityUtils.getAccountId());
        } else if (SecurityUtils.getClient() != AccountEnum.Client.ADMIN
                && SecurityUtils.getClient() != AccountEnum.Client.MMT_CHANNEL) {
            query.setState(StoreStyleTemplateEnum.State.ENABLE);
        }

        Page<StoreStyleTemplateRes> page = templateRepository.page(query);
        for (StoreStyleTemplateRes template : page.getRecords()) {
            StyleQuery stylesQuery = new StyleQuery();
            stylesQuery.setTemplateId(template.getId());
            stylesQuery.resetQueryList();
            template.setStyleList(TransferUtils.transfers(styleRepository.page(stylesQuery).getRecords(), StyleInfo.class));
        }
        return page;
    }

    /**
     * {@inheritDoc}
     */
    @Override
    public StoreStyleTemplateDTO detail(Long id) {
        StoreStyleTemplateDTO template = templateRepository.detail(id);
        if (template == null) {
            throw new PlatformException(BaseErrorCode.PARAM, "模板不存在");
        }
        return template;
    }

    /**
     * {@inheritDoc}
     */
    @Override
    @Transactional(rollbackFor = Exception.class)
    public void setDefault(Long templateId) {
        StoreStyleTemplateDTO template = templateRepository.detail(templateId);
        if (template == null || template.getState() == StoreStyleTemplateEnum.State.DEFAULT) {
            throw new PlatformException(BaseErrorCode.PARAM, "模板不存在或模板已为默认");
        }
        template.setState(StoreStyleTemplateEnum.State.DEFAULT);

        StoreStyleTemplateQuery query = new StoreStyleTemplateQuery();
        query.setState(StoreStyleTemplateEnum.State.DEFAULT);
        StoreStyleTemplateDTO detail = templateRepository.detail(query);
        detail.setState(StoreStyleTemplateEnum.State.ENABLE);

        templateRepository.batchSave(List.of(detail, template));
    }

    /**
     * {@inheritDoc}
     */
    @Override
    @Transactional(rollbackFor = Exception.class)
    public void update(StoreStyleTemplateReq req) {
        StoreStyleTemplateDTO template = detail(req.getId());
        if (template.getType() == StoreStyleTemplateEnum.Type.REFERENCE) {
            throw new PlatformException(BaseErrorCode.PARAM, "引用模板不可修改");
        }
        if (template.getType() == StoreStyleTemplateEnum.Type.MODEL_SHOP) {
            AccountEnum.Client client = SecurityUtils.getClient();
            if (client != AccountEnum.Client.ADMIN && client != AccountEnum.Client.MMT_CHANNEL) {
                throw new PlatformException(BaseErrorCode.PARAM, "当前账号无样板模板审核管理权");
            }
        } else {
            detail(req.getId());
        }
        if (req.getState() != null) {
            if (req.getState() != StoreStyleTemplateEnum.State.ENABLE
                    && req.getState() != StoreStyleTemplateEnum.State.DISABLE) {
                throw new PlatformException(BaseErrorCode.PARAM, "修改模板仅可设置启用或禁");
            }
            if (template.getState() == StoreStyleTemplateEnum.State.AUDITING
                    || (template.getType() == StoreStyleTemplateEnum.Type.MODEL_SHOP
                    && template.getAuditState() != AuditEnum.State.SUCCESS)) {
                throw new PlatformException(BaseErrorCode.PARAM, "样板模板须审核通过后方可修改启用状");
            }
        }
        if (req.getModelShopName() != null) {
            template.setModelShopName(req.getModelShopName());
        }
        if (req.getModelDescription() != null) {
            template.setModelDescription(req.getModelDescription());
        }
        if (req.getState() != null) {
            template.setState(req.getState());
        }
        templateRepository.save(template);
    }

    /**
     * {@inheritDoc}
     */
    @Override
    @Transactional(rollbackFor = Exception.class)
    public void delete(Long id) {
        StoreStyleTemplateDTO template = detail(id);
        if (template.getType() == StoreStyleTemplateEnum.Type.MODEL_SHOP) {
            AccountEnum.Client client = SecurityUtils.getClient();
            if (client != AccountEnum.Client.ADMIN && client != AccountEnum.Client.MMT_CHANNEL) {
                throw new PlatformException(BaseErrorCode.PARAM, "当前账号无样板模板审核管理权");
            }
        } else {
            detail(id);
        }
        if (template.getState() != StoreStyleTemplateEnum.State.ENABLE
                && template.getState() != StoreStyleTemplateEnum.State.DISABLE) {
            throw new PlatformException(BaseErrorCode.PARAM, "仅启用或禁用模板可删除");
        }

        StyleQuery query = new StyleQuery();
        query.setTemplateId(id);
        styleRepository.delete(query);
        templateRepository.delete(id);
    }

}






