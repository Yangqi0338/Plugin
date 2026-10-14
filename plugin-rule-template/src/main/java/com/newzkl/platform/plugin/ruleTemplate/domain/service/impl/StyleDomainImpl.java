package com.newzkl.platform.plugin.ruleTemplate.domain.service.impl;

import com.newzkl.platform.plugin.ruleTemplate.model.enums.StoreStyleTemplateEnum;

import cn.hutool.core.util.StrUtil;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.newzkl.platform.base.common.core.model.enums.CommonEnum;
import com.newzkl.platform.base.common.core.model.exception.BaseErrorCode;
import com.newzkl.platform.base.common.core.model.exception.PlatformException;
import com.newzkl.platform.base.common.core.utils.common.TransferUtils;
import com.newzkl.platform.base.common.ddd.model.auth.SecurityUtils;
import com.newzkl.platform.base.common.ddd.model.enums.store.StoreStyleEnum;
import com.newzkl.platform.plugin.ruleTemplate.domain.repository.StyleRepository;
import com.newzkl.platform.plugin.ruleTemplate.domain.repository.StoreStyleTemplateRepository;
import com.newzkl.platform.plugin.ruleTemplate.domain.service.StyleDomain;
import com.newzkl.platform.plugin.ruleTemplate.model.entity.StyleDTO;
import com.newzkl.platform.plugin.ruleTemplate.model.entity.StoreStyleTemplateDTO;
import com.newzkl.platform.plugin.ruleTemplate.model.query.StoreStyleTemplateQuery;
import com.newzkl.platform.plugin.ruleTemplate.model.query.StyleQuery;
import com.newzkl.platform.plugin.ruleTemplate.model.req.StyleReq;
import com.newzkl.platform.plugin.ruleTemplate.model.req.StyleUpdateReq;
import com.newzkl.platform.plugin.ruleTemplate.model.res.StyleRes;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;

/**
 * 样式领域服务实现，维护样式与模板编码关联，并校验编辑权限
 */
@Service
@RequiredArgsConstructor
public class StyleDomainImpl implements StyleDomain {
    /**
     * 样式持久化端口
     */
    private final StyleRepository styleRepository;

    /**
     * 所属模板及样式编码关联的持久化端口
     */
    private final StoreStyleTemplateRepository templateRepository;

    /**
     * {@inheritDoc}
     */
    @Override
    public Page<StyleRes> page(StyleQuery query) {
        if (StrUtil.isBlank(query.getTemplateCode())) {
            throw new PlatformException(BaseErrorCode.PARAM, "模板编码不能为空");
        }
        StoreStyleTemplateDTO template = templateRepository.detail(query.getTemplateCode());
        if (template == null) {
            throw new PlatformException(BaseErrorCode.PARAM, "模板不存在");
        }
        return TransferUtils.transferPage(styleRepository.page(query), StyleRes::new,
                (style, result) -> result.setIsHome(CommonEnum.YesOrNo.getByBool(
                        Objects.equals(style.getCode(), template.getStyleCode()))));
    }

    /**
     * {@inheritDoc}
     */
    @Override
    @Transactional(rollbackFor = Exception.class)
    public StyleDTO create(StyleReq req) {
        StoreStyleTemplateDTO template = templateDetail(req.getTemplateCode());
        if (req.getPageType() == null) {
            throw new PlatformException(BaseErrorCode.PARAM, "页面类型不能为空");
        }

        StyleDTO style = TransferUtils.transfer(req, StyleDTO::new);
        style.clear();
        style.setCode(null);
        style.setTemplateCode(template.getCode());
        style.setState(StoreStyleEnum.State.ENABLE);
        style = styleRepository.create(style);

        List<String> codes = template.getStyleCodeList() == null
                ? new ArrayList<>()
                : new ArrayList<>(template.getStyleCodeList());
        if (!codes.contains(style.getCode())) {
            codes.add(style.getCode());
        }
        template.setStyleCodeList(codes);
        templateRepository.save(template);
        return style;
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public StyleDTO copy(StyleDTO source, String templateCode) {
        StyleDTO copy = TransferUtils.transfer(source, StyleDTO::new);
        copy.clear();
        copy.setTemplateCode(templateCode);
        copy.setPreviewImage(source.getPreviewImage());
        copy.setCode(null);
        copy.setState(StoreStyleEnum.State.ENABLE);
        return styleRepository.create(copy);
    }

    /**
     * {@inheritDoc}
     */
    @Override
    @Transactional(rollbackFor = Exception.class)
    public void updateByCode(StyleUpdateReq req) {
        StyleDTO old = styleRepository.detail(req.getCode());
        if (old == null) {
            throw new PlatformException(BaseErrorCode.PARAM, "样式不存在");
        }
        if (req.getState() == StoreStyleEnum.State.ACTIVE) {
            req.setState(null);
        }

        StyleDTO update = TransferUtils.transfer(req, StyleDTO::new);
        styleRepository.update(update);
    }

    /**
     * {@inheritDoc}
     */
    @Override
    @Transactional(rollbackFor = Exception.class)
    public void delete(String styleCode) {
        StyleDTO style = styleRepository.detail(styleCode);
        if (style == null) {
            throw new PlatformException(BaseErrorCode.PARAM, "样式不存在");
        }
        StoreStyleTemplateDTO template = templateDetail(style.getTemplateCode());
        if (Objects.equals(template.getStyleCode(), styleCode)) {
            throw new PlatformException(BaseErrorCode.PARAM, "默认首页不能删除");
        }

        StyleQuery query = new StyleQuery();
        query.setCode(styleCode);
        query.setTemplateCode(template.getCode());
        if (styleRepository.delete(query) <= 0) {
            throw new PlatformException(BaseErrorCode.PARAM, "样式不存在");
        }

        List<String> codes = template.getStyleCodeList() == null
                ? new ArrayList<>()
                : new ArrayList<>(template.getStyleCodeList());
        codes.remove(styleCode);
        template.setStyleCodeList(codes);
        templateRepository.save(template);
    }

    /**
     * {@inheritDoc}
     */
    @Override
    public StyleDTO getActiveStyle(String styleCode) {
        if (StrUtil.isBlank(styleCode)) {
            return null;
        }
        StyleQuery query = new StyleQuery();
        query.setCode(styleCode);
        query.setState(StoreStyleEnum.State.ACTIVE);

        return styleRepository.detail(query);
    }

    /**
     * {@inheritDoc}
     */
    @Override
    public StyleDTO detail(String styleCode) {
        return styleRepository.detail(styleCode);
    }

    /**
     * {@inheritDoc}
     */
    @Override
    @Transactional(rollbackFor = Exception.class)
    public void setHomeStyle(String styleCode) {
        StyleDTO style = styleRepository.detail(styleCode);
        if (style == null) {
            throw new PlatformException(BaseErrorCode.PARAM, "样式不存在");
        }
        if (style.getPageType() != StoreStyleEnum.PageType.HOME_PAGE) {
            throw new PlatformException(BaseErrorCode.PARAM, "仅首页样式可设为默认");
        }
        StoreStyleTemplateDTO template = templateRepository.detail(style.getTemplateCode());
        if (template.getStyleCodeList() == null
                || !template.getStyleCodeList().contains(styleCode)) {
            throw new PlatformException(BaseErrorCode.PARAM, "样式不在模板列表中");
        }

        if (!Objects.equals(template.getStyleCode(), styleCode)) {
            StyleDTO old = styleRepository.detail(template.getStyleCode());
            if (old != null && old.getState() == StoreStyleEnum.State.ACTIVE) {
                old.setState(StoreStyleEnum.State.ENABLE);
                styleRepository.update(old);
            }

            template.setStyleCode(styleCode);
            templateRepository.save(template);
        }
    }

    /**
     * 读取并校验模板存在、非样板店快照且归当前账号所有
     *
     * @param templateCode 待校验的模板主键
     * @return 可由当前账号编辑的模板
     */
    private StoreStyleTemplateDTO templateDetail(String templateCode) {
        StoreStyleTemplateDTO template = templateRepository.detail(templateCode);
        if (template == null) {
            throw new PlatformException(BaseErrorCode.PARAM, "模板不存在");
        }
        if (template.getType() == StoreStyleTemplateEnum.Type.MODEL_SHOP) {
            throw new PlatformException(BaseErrorCode.PARAM, "样板店快照不可编辑");
        }
        return template;
    }

}
