package com.newzkl.platform.plugin.ruleTemplate.application.service.impl;

import com.newzkl.platform.base.common.core.model.exception.ThrowsException;
import cn.hutool.core.collection.CollUtil;
import cn.hutool.core.util.ObjectUtil;
import cn.hutool.core.util.StrUtil;
import com.newzkl.platform.base.biz.store.facade.model.StoreInfoRpcVO;
import com.newzkl.platform.base.common.core.model.enums.CommonEnum;
import com.newzkl.platform.base.common.core.model.exception.BaseErrorCode;
import com.newzkl.platform.base.common.core.model.exception.PlatformException;
import com.newzkl.platform.base.common.core.utils.common.TransferUtils;
import com.newzkl.platform.base.common.ddd.model.auth.SecurityUtils;
import com.newzkl.platform.base.common.ddd.model.enums.account.AccountEnum;
import com.newzkl.platform.base.common.ddd.model.enums.store.StoreStyleEnum;
import com.newzkl.platform.plugin.ruleTemplate.application.service.StoreStyleTemplateService;
import com.newzkl.platform.plugin.ruleTemplate.domain.adapt.api.LocalMessageApi;
import com.newzkl.platform.plugin.ruleTemplate.domain.adapt.api.StoreApi;
import com.newzkl.platform.plugin.ruleTemplate.domain.repository.StoreStyleTemplateRepository;
import com.newzkl.platform.plugin.ruleTemplate.domain.repository.StyleRepository;
import com.newzkl.platform.plugin.ruleTemplate.domain.service.StoreStyleTemplateDomain;
import com.newzkl.platform.plugin.ruleTemplate.domain.service.StyleDomain;
import com.newzkl.platform.plugin.ruleTemplate.model.entity.StoreStyleTemplateDTO;
import com.newzkl.platform.plugin.ruleTemplate.model.entity.StyleDTO;
import com.newzkl.platform.plugin.ruleTemplate.model.enums.StoreStyleTemplateEnum;
import com.newzkl.platform.plugin.ruleTemplate.model.event.TemplateUsedEvent;
import com.newzkl.platform.plugin.ruleTemplate.model.query.StoreStyleTemplateQuery;
import com.newzkl.platform.plugin.ruleTemplate.model.query.StyleQuery;
import com.newzkl.platform.plugin.ruleTemplate.model.req.StoreStyleTemplateReq;
import com.newzkl.platform.plugin.ruleTemplate.model.res.StoreStyleAppDetailRes;
import com.newzkl.platform.plugin.ruleTemplate.model.res.StoreStyleTemplateAppRes;
import com.newzkl.platform.plugin.ruleTemplate.model.res.StoreStyleTemplateRes;
import com.newzkl.platform.plugin.ruleTemplate.model.res.StyleInfo;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.*;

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
    private final LocalMessageApi localMessageApi;

    /**
     * {@inheritDoc}
     */
    @Override
    @Transactional(rollbackFor = Exception.class)
    public StoreStyleTemplateDTO create(StoreStyleTemplateReq req) {
        StoreStyleTemplateDTO template = req.getModelShopCode() == null || req.getModelShopCode().isBlank()
                ? templateDomain.create(req)
                : templateDomain.useModelShop(req);
        return toRes(template);
    }

    @Override
    public StoreStyleTemplateRes detail(String code) {
        return toRes(templateDomain.detail(code));
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public StoreStyleTemplateDTO copy(String code) {
        return templateDomain.copy(code);
    }

    private StoreStyleTemplateRes toRes(StoreStyleTemplateDTO template) {
        StoreStyleTemplateRes result = TransferUtils.transfer(template, StoreStyleTemplateRes::new);
        StyleQuery query = new StyleQuery();
        query.setTemplateCode(template.getCode());
        query.resetQueryList();
        List<StyleDTO> styles = styleRepository.page(query).getRecords();
        result.setStyleList(TransferUtils.transfers(styles, StyleInfo::new, (source, target) -> target.setIsHome(
                Objects.equals(source.getCode(), template.getStyleCode())
                        ? com.newzkl.platform.base.common.core.model.enums.CommonEnum.YesOrNo.YES
                        : com.newzkl.platform.base.common.core.model.enums.CommonEnum.YesOrNo.NO)));
        result.setGoodsNum((int) styles.stream().flatMap(style -> ObjectUtil.defaultIfNull(style.getGoodsIdList(), List.<Long>of()).stream()).distinct().count());
        return result;
    }

    /**
     * {@inheritDoc}
     */
    @Override
    public List<StoreStyleTemplateAppRes> list(StoreStyleTemplateQuery query) {
        // 检查当前登录账号
        Long accountId = SecurityUtils.getAccountId();
        ThrowsException.isTrue(accountId == null, BaseErrorCode.PARAM, "当前账号不存在");

        // 排除样板店，只查个人模板与引用模板
        query.resetQueryList();
        query.setIsModelShop(CommonEnum.YesOrNo.NO);
        query.setTypeList(CollUtil.newArrayList(StoreStyleTemplateEnum.Type.NORMAL, StoreStyleTemplateEnum.Type.REFERENCE));

        // 逐条按绑定首页补样式内容、预览图与是否在用
        return TransferUtils.transfers(templateRepository.page(query).getRecords(), StoreStyleTemplateAppRes::new,
                (template, result) -> {
                    StyleDTO home = styleRepository.detail(template.getStyleCode());
                    if (home != null) {
                        result.setStyleContent(home.getStyleContent());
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
    public void use(String code) {
        // 检查模板类型，样板店模板不允许直接发布
        StoreStyleTemplateDTO template = detail(code);
        ThrowsException.isTrue(template.getType() == StoreStyleTemplateEnum.Type.MODEL_SHOP, BaseErrorCode.PARAM, "样板店模板不允许发布");

        // 检查模板绑定的首页与模板自身的启用状态
        StyleDTO style = styleDomain.detail(template.getStyleCode());
        ThrowsException.isTrue(style.getPageType() != StoreStyleEnum.PageType.HOME_PAGE, BaseErrorCode.PARAM, "模板未关联首页");
        ThrowsException.isTrue(template.getState() != StoreStyleTemplateEnum.State.ENABLE, BaseErrorCode.PARAM, "错误的模板或首页状态");

        // 发布模板：激活首页并绑定到当前渠道门店
        publish(template);

        // 发MQ累加该模板的使用门店数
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

        // 定位当前账号下已在用的模板
        Long channelId = SecurityUtils.getAccountId();
        StoreStyleTemplateQuery activeQuery = new StoreStyleTemplateQuery();
        activeQuery.setState(StoreStyleTemplateEnum.State.ACTIVE);
        activeQuery.resetQueryList();

        // 原在用模板连同其首页一起降为启用态
        for (StoreStyleTemplateDTO active : templateRepository.page(activeQuery).getRecords()) {
            active.setState(StoreStyleTemplateEnum.State.ENABLE);
            templateRepository.save(active);

            // 首页置为非活动
            StyleDTO activeStyle = styleRepository.detail(active.getStyleCode());
            if (activeStyle != null && activeStyle.getState() == StoreStyleEnum.State.ACTIVE) {
                activeStyle.setState(StoreStyleEnum.State.ENABLE);
                styleRepository.update(activeStyle);
            }
        }

        // 目标首页置为在用
        StyleDTO home = styleRepository.detail(styleCode);
        home.setState(StoreStyleEnum.State.ACTIVE);
        styleRepository.update(home);

        // 检查当前渠道的门店
        StoreInfoRpcVO store = storeApi.storeByChannelId(channelId);
        ThrowsException.isTrue(store == null, BaseErrorCode.PARAM, "当前账号没有门店");

        // 上架模板商品，并把首页编码写到门店
        storeApi.shelfGoods(channelId, resolveSpuIds(template));
        storeApi.updateStyleCode(store.getId(), styleCode);

        // 模板置为在用
        template.setState(StoreStyleTemplateEnum.State.ACTIVE);
        templateRepository.save(template);
    }

    /**
     * 汇总模板内全部样式对应的商品SPU集合
     *
     * <p>优先取样式保存的SPU集合; 历史样式按模板源渠道商把商品清单兜底解析为SPU</p>
     *
     * @param template 待发布的模板
     * @return 去重后的SPU集合, 无商品时为空列表
     */
    private List<Long> resolveSpuIds(StoreStyleTemplateDTO template) {
        Set<Long> spuIds = new LinkedHashSet<>();
        List<Long> legacyGoodsIds = new ArrayList<>();
        for (String code : template.getStyleCodeList()) {
            StyleDTO style = styleRepository.detail(code);
            if (style == null) {
                continue;
            }
            if (CollUtil.isNotEmpty(style.getSpuIdList())) {
                spuIds.addAll(style.getSpuIdList());
            } else if (CollUtil.isNotEmpty(style.getGoodsIdList())) {
                legacyGoodsIds.addAll(style.getGoodsIdList());
            }
        }
        if (CollUtil.isNotEmpty(legacyGoodsIds)) {
            Long sourceChannelId = template.getModelShopCreatorId() != null
                    ? template.getModelShopCreatorId() : template.getCreatorId();
            if (sourceChannelId != null) {
                spuIds.addAll(storeApi.spuIdsByGoodsIds(sourceChannelId, legacyGoodsIds));
            }
        }
        return new ArrayList<>(spuIds);
    }

    /**
     * {@inheritDoc}
     */
    @Override
    public StoreStyleAppDetailRes getStyle(Long accountId, StoreStyleEnum.PageType pageType) {
        // 非个人中心页的入参归一化为不传, 保持已上线首页链路行为不变
        boolean minePage = pageType == StoreStyleEnum.PageType.MINE_PAGE;

        Long storeId = null;
        if (SecurityUtils.getClient() == AccountEnum.Client.USER) {
            storeId = storeApi.defaultStoreId(accountId);
        } else if (SecurityUtils.getClient() == AccountEnum.Client.CHANNEL) {
            storeId = accountId;
        }

        StoreInfoRpcVO store = storeApi.store(storeId);
        StyleDTO style;
        StoreStyleTemplateDTO template;
        String styleCode = store.getStyleCode();
        if (StrUtil.isNotBlank(styleCode)) {
            // 门店绑定首页须为在用(已发布)态, 个人中心页的模板定位口径与取首页一致
            style = styleDomain.getActiveStyle(styleCode);
            template = style == null ? null : ownerTemplate(styleCode);
        } else {
            StoreStyleTemplateQuery query = new StoreStyleTemplateQuery();
            query.setFilter(CommonEnum.YesOrNo.NO);
            query.setState(StoreStyleTemplateEnum.State.DEFAULT);
            query.resetQuerySingle();
            template = CollUtil.getFirst(templateRepository.page(query).getRecords());
            style = template == null ? null : styleRepository.detail(template.getStyleCode());
        }
        // 个人中心页改取模板下的个人中心类型页面
        if (minePage) {
            style = template == null ? null : mineStyle(template);
        }
        if (style == null) {
            return null;
        }

        // 已删除的样式字段只在小程序兼容响应中由模板补回。
        StoreStyleAppDetailRes transfer = TransferUtils.transfer(style, StoreStyleAppDetailRes.class);
        transfer.setStyleCode(style.getCode());
        transfer.setStyleName(style.getName());
        transfer.setNavConfig(template == null ? null : template.getNavConfig());
        return transfer;
    }

    /**
     * 按首页样式编码查询归属模板
     *
     * <p>放行账号过滤, 供小程序兼容响应补回模板级字段</p>
     *
     * @param styleCode 模板绑定的首页样式编码
     * @return 归属模板, 未命中返回 null
     */
    private StoreStyleTemplateDTO ownerTemplate(String styleCode) {
        StoreStyleTemplateQuery query = new StoreStyleTemplateQuery();
        query.setStyleCode(styleCode);
        query.setFilter(CommonEnum.YesOrNo.NO);
        return CollUtil.getFirst(templateRepository.page(query).getRecords());
    }

    /**
     * 查询模板下的个人中心页
     *
     * <p>个人中心页不参与发布激活, 不能按在用态过滤, 仅排除停用态</p>
     *
     * @param template 归属模板
     * @return 个人中心样式, 未命中返回 null
     */
    private StyleDTO mineStyle(StoreStyleTemplateDTO template) {
        StyleQuery query = new StyleQuery();
        query.setTemplateCode(template.getCode());
        query.setPageType(StoreStyleEnum.PageType.MINE_PAGE);
        query.setStateNot(StoreStyleEnum.State.DISABLE);
        return CollUtil.getFirst(styleRepository.page(query).getRecords());
    }

}
