package com.newzkl.platform.plugin.ruleTemplate.domain.service.impl;

import cn.hutool.core.collection.CollUtil;
import cn.hutool.core.util.StrUtil;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.newzkl.platform.base.common.core.model.exception.BaseErrorCode;
import com.newzkl.platform.base.common.core.model.exception.PlatformException;
import com.newzkl.platform.base.common.core.utils.common.TransferUtils;
import com.newzkl.platform.plugin.ruleTemplate.domain.repository.AppPageRepository;
import com.newzkl.platform.plugin.ruleTemplate.domain.service.AppPageDomain;
import com.newzkl.platform.plugin.ruleTemplate.model.entity.AppPageDTO;
import com.newzkl.platform.plugin.ruleTemplate.model.enums.AppPageEnum;
import com.newzkl.platform.plugin.ruleTemplate.model.query.AppPageQuery;
import com.newzkl.platform.plugin.ruleTemplate.model.req.AppPageReq;
import com.newzkl.platform.plugin.ruleTemplate.model.res.AppPageRes;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.Collections;
import java.util.List;

/**
 * 小程序页面路由领域服务实现
 *
 * @author KC
 */
@Service
@RequiredArgsConstructor
public class AppPageDomainImpl implements AppPageDomain {

    private final AppPageRepository appPageRepository;

    @Override
    public Page<AppPageRes> page(AppPageQuery query) {
        return TransferUtils.transferPage(appPageRepository.page(query), AppPageRes.class);
    }

    @Override
    public AppPageDTO detail(Long id) {
        AppPageDTO appPage = appPageRepository.getById(id);
        if (appPage == null) {
            throw new PlatformException(BaseErrorCode.PARAM, "页面不存在");
        }
        return appPage;
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void create(AppPageReq req) {
        AppPageDTO appPage = TransferUtils.transfer(req, AppPageDTO::new);
        checkShowUrl(appPage);
        appPageRepository.create(appPage);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void update(AppPageReq req) {
        if (req.getId() == null) {
            throw new PlatformException(BaseErrorCode.PARAM, "ID不能为空");
        }
        detail(req.getId());
        AppPageDTO appPage = TransferUtils.transfer(req, AppPageDTO::new);
        checkShowUrl(appPage);
        appPageRepository.update(appPage);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void delete(Long id) {
        detail(id);
        appPageRepository.deleteById(id);
    }

    @Override
    public List<AppPageDTO> listByIds(List<Long> ids) {
        if (CollUtil.isEmpty(ids)) {
            return Collections.emptyList();
        }
        return appPageRepository.listByIds(ids);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public Long saveOrUpdateStyleCode(Long pageId, String styleCode, String styleName) {
        if (pageId == null) {
            // pageId 空新建 AppPage, name 兜底 styleName(D9)
            AppPageDTO appPage = new AppPageDTO();
            appPage.setName(StrUtil.isNotBlank(styleName) ? styleName : styleCode);
            appPage.setStyleCode(styleCode);
            appPageRepository.create(appPage);
            return appPage.getId();
        }
        AppPageDTO appPage = detail(pageId);
        appPage.setStyleCode(styleCode);
        appPageRepository.update(appPage);
        return pageId;
    }

    /**
     * 展示地址条件校验(D3): TEXT 强制置空, IMAGE/VIDEO 必传
     */
    private void checkShowUrl(AppPageDTO appPage) {
        if (appPage.getShowType() == AppPageEnum.ShowType.TEXT) {
            appPage.setShowUrl(null);
        } else if (appPage.getShowType() != null && StrUtil.isBlank(appPage.getShowUrl())) {
            throw new PlatformException(BaseErrorCode.PARAM, "图片/视频展示类型必须传展示地址");
        }
    }
}
