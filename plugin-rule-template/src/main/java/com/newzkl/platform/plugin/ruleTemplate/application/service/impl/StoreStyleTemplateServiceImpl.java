package com.newzkl.platform.plugin.ruleTemplate.application.service.impl;

import com.newzkl.platform.base.common.core.model.exception.BaseErrorCode;
import com.newzkl.platform.base.common.core.model.exception.PlatformException;
import com.newzkl.platform.base.common.core.utils.common.TransferUtils;
import com.newzkl.platform.base.common.ddd.model.auth.SecurityUtils;
import com.newzkl.platform.base.common.ddd.model.enums.account.AccountEnum;
import com.newzkl.platform.base.common.ddd.model.enums.store.StoreStyleEnum;
import com.newzkl.platform.plugin.ruleTemplate.model.enums.StoreStyleTemplateEnum;
import com.newzkl.platform.plugin.ruleTemplate.application.service.StoreStyleTemplateService;
import com.newzkl.platform.plugin.ruleTemplate.domain.adapt.api.StoreApi;
import com.newzkl.platform.plugin.ruleTemplate.domain.adapt.api.StoreBinding;
import com.newzkl.platform.plugin.ruleTemplate.domain.adapt.api.StyleGoodsApi;
import com.newzkl.platform.plugin.ruleTemplate.domain.adapt.api.LocalMessageApi;
import com.newzkl.platform.plugin.ruleTemplate.model.event.TemplateUsedEvent;
import com.newzkl.platform.plugin.ruleTemplate.domain.repository.StyleRepository;
import com.newzkl.platform.plugin.ruleTemplate.domain.repository.StoreStyleTemplateRepository;
import com.newzkl.platform.plugin.ruleTemplate.domain.service.StyleDomain;
import com.newzkl.platform.plugin.ruleTemplate.domain.service.StoreStyleTemplateDomain;
import com.newzkl.platform.plugin.ruleTemplate.model.entity.StyleDTO;
import com.newzkl.platform.plugin.ruleTemplate.model.entity.StoreStyleTemplateDTO;
import com.newzkl.platform.plugin.ruleTemplate.model.req.StyleReq;
import com.newzkl.platform.plugin.ruleTemplate.model.req.StoreStyleTemplateReq;
import com.newzkl.platform.plugin.ruleTemplate.model.query.StoreStyleTemplateQuery;
import com.newzkl.platform.plugin.ruleTemplate.model.res.StoreStyleTemplateAppRes;
import com.newzkl.platform.plugin.ruleTemplate.model.res.StoreStyleAppDetailRes;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Isolation;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.Set;
import java.util.Objects;

/**
 * 门店样式模板应用服务
 *
 * <p>管理样式保存、商品选品、默认首页切换与门店首页发布</p>
 *
 * @author KC
 */
@Service
@RequiredArgsConstructor
public class StoreStyleTemplateServiceImpl implements StoreStyleTemplateService {
    private final StyleDomain styleDomain;
    private final StoreStyleTemplateDomain templateDomain;
    private final StyleRepository styleRepository;
    private final StoreStyleTemplateRepository templateRepository;
    private final StoreApi storeApi;
    private final StyleGoodsApi goodsApi;
    private final LocalMessageApi localMessageApi;

    /**
     * {@inheritDoc}
     */
    @Override
    @Transactional(rollbackFor = Exception.class)
    public StoreStyleTemplateDTO create(StoreStyleTemplateReq req) {
        StoreStyleTemplateDTO template = templateDomain.create(req);
        if (req.getModelShopId() != null) {
            Set<Long> goods = new LinkedHashSet<>();
            for (String styleCode : template.getStyleCodeList()) {
                StyleDTO style = styleDomain.requireOwned(styleCode);
                if (style.getGoodsIdList() != null) {
                    goods.addAll(style.getGoodsIdList());
                }
            }
            if (!goods.isEmpty()) {
                Long sourceChannelId = template.getModelShopCreatorId();
                goodsApi.syncStoreGoods(sourceChannelId, SecurityUtils.getAccountId(), new ArrayList<>(goods));
            }
        }
        return template;
    }

    /**
     * {@inheritDoc}
     */
    @Override
    public List<StoreStyleTemplateAppRes> list(StoreStyleTemplateQuery query) {
        Long accountId = SecurityUtils.getAccountId();
        if (accountId == null) {
            throw new PlatformException(BaseErrorCode.PARAM, "当前账号不存");
        }
        query.setType(null);
        query.setCreatorId(accountId);
        query.setStateNot(StoreStyleTemplateEnum.State.AUDITING);
        query.resetQueryList();
        return TransferUtils.transfers(templateRepository.page(query).getRecords(), StoreStyleTemplateAppRes::new,
                (template, result) -> {
                    StyleDTO home = styleRepository.detail(template.getStyleCode());
                    if (home != null && Objects.equals(home.getTemplateId(), template.getId())) {
                        result.setStyleContent(home.getStyleContent());
                        result.setGoodsIdList(home.getGoodsIdList());
                        result.setPreviewImage(home.getPreviewImage());
                        result.setInUse(home.getState() == StoreStyleEnum.State.ACTIVE);
                    }
                });
    }

    /**
     * {@inheritDoc}
     */
    @Override
    @Transactional(rollbackFor = Exception.class)
    public void use(Long templateId) {
        StoreStyleTemplateDTO template = templateDomain.detail(templateId);
        if (template.getType() == StoreStyleTemplateEnum.Type.MODEL_SHOP) {
            throw new PlatformException(BaseErrorCode.PARAM, "样板店模板不允许发布");
        }
        StyleDTO style = styleDomain.requireOwned(template.getStyleCode());
        if (style.getPageType() != StoreStyleEnum.PageType.HOME_PAGE) {
            throw new PlatformException(BaseErrorCode.PARAM, "模板未关联首页");
        }
        if (template.getState() != StoreStyleTemplateEnum.State.ENABLE
                || style.getState() == StoreStyleEnum.State.DISABLE) {
            throw new PlatformException(BaseErrorCode.PARAM, "错误的模板或首页状态");
        }

        publish(template);
        localMessageApi.publishTemplateUsed(new TemplateUsedEvent(template.getId()));
    }

    /**
     * 激活模板绑定的首页，并将首页编码写入当前渠道门店。
     *
     * <p>先校验启用状态与模板关系，再将门店原 ACTIVE 首页降为 ENABLE
     * 传入样式与模板的归属由调用方完成校验</p>
     *
     * @param template 样式所属的个人模板
     */
    private void publish(StoreStyleTemplateDTO template) {
        String styleCode = template.getStyleCode();

        Long channelId = SecurityUtils.getAccountId();
        StoreStyleTemplateQuery activeQuery = new StoreStyleTemplateQuery();
        activeQuery.setCreatorId(channelId);
        activeQuery.setState(StoreStyleTemplateEnum.State.ACTIVE);
        activeQuery.resetQueryList();
        for (StoreStyleTemplateDTO active : templateRepository.page(activeQuery).getRecords()) {
            active.setState(StoreStyleTemplateEnum.State.ENABLE);
            templateRepository.save(active);
            if (active.getStyleCodeList() != null) {
                for (String activeCode : active.getStyleCodeList()) {
                    StyleDTO activeStyle = styleRepository.detail(activeCode);
                    if (activeStyle != null && activeStyle.getState() == StoreStyleEnum.State.ACTIVE) {
                        activeStyle.setState(StoreStyleEnum.State.ENABLE);
                        styleRepository.update(activeStyle);
                    }
                }
            }
        }
        StyleDTO home = styleRepository.detail(styleCode);
        home.setState(StoreStyleEnum.State.ACTIVE);
        styleRepository.update(home);
        StoreBinding store = storeApi.storeByChannelId(channelId);
        if (store == null) {
            throw new PlatformException(BaseErrorCode.PARAM, "当前账号没有门店");
        }
        List<Long> allGoods = new ArrayList<>();
        StoreStyleTemplateQuery detailQuery = new StoreStyleTemplateQuery();
        detailQuery.setId(template.getId());
        StoreStyleTemplateDTO current = templateRepository.detail(detailQuery);
        if (current.getStyleCodeList() != null) {
            for (String code : current.getStyleCodeList()) {
                StyleDTO style = styleRepository.detail(code);
                if (style != null && style.getGoodsIdList() != null) {
                    allGoods.addAll(style.getGoodsIdList());
                }
            }
        }
        goodsApi.shelfGoods(channelId, allGoods.stream().filter(Objects::nonNull).distinct().toList());
        storeApi.updateStyleCode(store.id(), styleCode);
        template.setState(StoreStyleTemplateEnum.State.ACTIVE);
        templateRepository.save(template);
    }

    /**
     * 为样式保存执行选品，扣位数量只按尚未铺货的去重商品计算
     *
     * <p>普通模板直接选品；有样板来源时，将源渠道已有商品复制铺货，其它商品走普通选品
     * 渠道锁覆盖过滤、扣位与铺货，直到外层事务完成才释放</p>
     *
     * @param goodsIdList 本次商品列表
     * @param template 模板
     */
    @Override
    @Transactional(rollbackFor = Exception.class)
    public void selectGoods(List<Long> goodsIdList, StoreStyleTemplateDTO template) {
        List<Long> goods = goodsIdList == null ? List.of() : goodsIdList.stream()
                .filter(Objects::nonNull)
                .distinct()
                .toList();
        if (goods.isEmpty()) {
            return;
        }

        if (goods.isEmpty()) return;
        goodsApi.syncStoreGoods(template.getModelShopCreatorId(), SecurityUtils.getAccountId(), goods);
    }

    /**
     * {@inheritDoc}
     */
    @Override
    public StoreStyleAppDetailRes getStyle(Long accountId) {
        Long storeId = null;
        if (SecurityUtils.getClient() == AccountEnum.Client.USER) {
            storeId = storeApi.defaultStoreId(accountId);
        } else if (SecurityUtils.getClient() == AccountEnum.Client.CHANNEL) {
            storeId = accountId;
        }

        StoreBinding store = storeId == null ? null : storeApi.storeById(storeId);
        StyleDTO style;
        if (store != null && store.styleCode() != null && !store.styleCode().isBlank()) {
            style = styleDomain.getActiveStyle(store.styleCode());
        } else {
            StoreStyleTemplateQuery query = new StoreStyleTemplateQuery();
            query.setState(StoreStyleTemplateEnum.State.DEFAULT);
            query.resetQuerySingle();
            StoreStyleTemplateDTO defaultTemplate = templateRepository.detail(query);
            style = defaultTemplate == null ? null : styleRepository.detail(defaultTemplate.getStyleCode());
            if (style != null && (style.getState() == StoreStyleEnum.State.DISABLE
                    || style.getPageType() != StoreStyleEnum.PageType.HOME_PAGE
                    || !Objects.equals(style.getTemplateId(), defaultTemplate.getId())
                    || defaultTemplate.getStyleCodeList() == null
                    || !defaultTemplate.getStyleCodeList().contains(style.getStyleCode()))) {
                return null;
            }
        }
        if (style == null) {
            return null;
        }

        // 已删除的样式字段只在小程序兼容响应中由模板补回。
        StoreStyleAppDetailRes result = TransferUtils.transfer(style, StoreStyleAppDetailRes.class);
        StoreStyleTemplateDTO template = templateRepository.detail(style.getTemplateId());
        if (template != null) {
            result.setPackageDescribe(template.getModelDescription());
            if (template.getStyleCodeList() != null) {
                result.setPageStyleCodeList(template.getStyleCodeList().stream()
                        .filter(code -> !Objects.equals(code, style.getStyleCode()))
                        .toList());
            }
        }
        return result;
    }

}

