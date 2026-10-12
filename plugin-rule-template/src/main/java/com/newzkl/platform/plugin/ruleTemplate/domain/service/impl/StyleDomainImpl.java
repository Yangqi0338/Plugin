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
        Long accountId = SecurityUtils.getAccountId();
        if (accountId == null) {
            throw new PlatformException(BaseErrorCode.PARAM, "当前账号不存在");
        }
        query.setCreatorId(accountId);
        if (query.getTemplateId() != null) {
            detail(query.getTemplateId());
        }
        return TransferUtils.transferPage(styleRepository.page(query), StyleRes.class);
    }

    /**
     * {@inheritDoc}
     */
    @Override
    @Transactional(rollbackFor = Exception.class)
    public StyleDTO create(StyleReq req) {
        StoreStyleTemplateDTO template = detail(req.getTemplateId());
        if (req.getPageType() == null) {
            throw new PlatformException(BaseErrorCode.PARAM, "页面类型不能为空");
        }
        if (req.getState() == StoreStyleEnum.State.ACTIVE) {
            throw new PlatformException(BaseErrorCode.PARAM, "请使用模板use设置发布状态");
        }

        StyleDTO style = TransferUtils.transfer(req, StyleDTO::new);
        style.clear();
        style.setCode(null);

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

    /**
     * {@inheritDoc}
     */
    @Override
    @Transactional(rollbackFor = Exception.class)
    public void updateByCode(StyleReq req) {
        StyleDTO old = requireOwned(req.getCode());
        if (req.getState() == StoreStyleEnum.State.ACTIVE) {
            throw new PlatformException(BaseErrorCode.PARAM, "请使用模板use设置发布状态");
        }
        if (req.getTemplateId() != null
                && !Objects.equals(old.getTemplateId(), req.getTemplateId())) {
            throw new PlatformException(BaseErrorCode.PARAM, "样式不能移动至其他模板");
        }
        StoreStyleTemplateDTO template = detail(old.getTemplateId());
        if (Objects.equals(template.getStyleCode(), old.getCode())
                && req.getPageType() != null
                && req.getPageType() != StoreStyleEnum.PageType.HOME_PAGE) {
            throw new PlatformException(BaseErrorCode.PARAM, "默认首页不能修改页面类型");
        }

        StyleDTO update = TransferUtils.transfer(req, StyleDTO::new);
        update.setId(old.getId());
        update.setTemplateId(old.getTemplateId());
        update.setCreatorId(old.getCreatorId());
        // 可显式启禁用；省略状态时保留原值，激活仅由发布流程维护。
        update.setState(req.getState() == null
                ? old.getState()
                : req.getState());
        styleRepository.update(update);
    }

    /**
     * {@inheritDoc}
     */
    @Override
    @Transactional(rollbackFor = Exception.class)
    public void delete(String styleCode) {
        StyleDTO style = requireOwned(styleCode);
        StoreStyleTemplateDTO template = detail(style.getTemplateId());
        if (Objects.equals(template.getStyleCode(), styleCode)) {
            throw new PlatformException(BaseErrorCode.PARAM, "默认首页不能删除");
        }

        StyleQuery query = new StyleQuery();
        query.setCode(styleCode);
        query.setTemplateId(template.getId());
        query.setCreatorId(SecurityUtils.getAccountId());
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
        query.resetQuerySingle();
        query.setCode(styleCode);
        query.setState(StoreStyleEnum.State.ACTIVE);

        List<StyleDTO> styles = styleRepository.page(query).getRecords();
        return styles.isEmpty() ? null : styles.get(0);
    }

    /**
     * {@inheritDoc}
     */
    @Override
    public StyleDTO getByStyleCode(String styleCode) {
        return styleRepository.detail(styleCode);
    }

    /**
     * {@inheritDoc}
     */
    @Override
    public StyleDTO requireOwned(String styleCode) {
        StyleDTO style = styleRepository.detail(styleCode);
        if (style == null) {
            throw new PlatformException(BaseErrorCode.PARAM, "样式不存在");
        }
        detail(style.getTemplateId());
        if (!Objects.equals(style.getCreatorId(), SecurityUtils.getAccountId())) {
            throw new PlatformException(BaseErrorCode.PARAM, "无权操作该样式");
        }
        return style;
    }

    /**
     * {@inheritDoc}
     */
    @Override
    @Transactional(rollbackFor = Exception.class)
    public void setHomeStyle(String styleCode) {
        StyleDTO style = requireOwned(styleCode);
        if (style.getPageType() != StoreStyleEnum.PageType.HOME_PAGE) {
            throw new PlatformException(BaseErrorCode.PARAM, "仅首页样式可设为默认");
        }
        StoreStyleTemplateDTO template = detail(style.getTemplateId());
        if (template.getStyleCodeList() == null
                || !template.getStyleCodeList().contains(styleCode)) {
            throw new PlatformException(BaseErrorCode.PARAM, "样式不在模板列表中");
        }

        if (!Objects.equals(template.getStyleCode(), styleCode)) {
            StyleDTO old = styleRepository.detail(template.getStyleCode());
            if (old != null
                    && Objects.equals(old.getTemplateId(), template.getId())
                    && old.getState() == StoreStyleEnum.State.ACTIVE) {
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
     * @param id 待校验的模板主键
     * @return 可由当前账号编辑的模板
     */
    private StoreStyleTemplateDTO detail(Long id) {
        if (id == null) {
            throw new PlatformException(BaseErrorCode.PARAM, "模板ID不能为空");
        }
        StoreStyleTemplateQuery query = new StoreStyleTemplateQuery();
        query.setId(id);
        query.resetQuerySingle();
        StoreStyleTemplateDTO template = templateRepository.detail(query);
        if (template == null) {
            throw new PlatformException(BaseErrorCode.PARAM, "模板不存在");
        }
        if (template.getType() == StoreStyleTemplateEnum.Type.MODEL_SHOP) {
            throw new PlatformException(BaseErrorCode.PARAM, "样板店快照不可编辑");
        }
        if (SecurityUtils.getAccountId() == null
                || !Objects.equals(template.getCreatorId(), SecurityUtils.getAccountId())) {
            throw new PlatformException(BaseErrorCode.PARAM, "无权操作该模板");
        }
        return template;
    }

}

