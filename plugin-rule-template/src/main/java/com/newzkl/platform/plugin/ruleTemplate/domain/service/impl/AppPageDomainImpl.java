package com.newzkl.platform.plugin.ruleTemplate.domain.service.impl;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.newzkl.platform.base.common.core.model.exception.BaseErrorCode;
import com.newzkl.platform.base.common.core.model.exception.PlatformException;
import com.newzkl.platform.base.common.core.utils.common.TransferUtils;
import com.newzkl.platform.plugin.ruleTemplate.domain.repository.AppPageRepository;
import com.newzkl.platform.plugin.ruleTemplate.domain.service.AppPageDomain;
import com.newzkl.platform.plugin.ruleTemplate.model.entity.AppPageDTO;
import com.newzkl.platform.plugin.ruleTemplate.model.query.AppPageQuery;
import com.newzkl.platform.plugin.ruleTemplate.model.req.AppPageReq;
import com.newzkl.platform.plugin.ruleTemplate.model.res.AppPageRes;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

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
        appPageRepository.update(appPage);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void delete(Long id) {
        detail(id);
        appPageRepository.deleteById(id);
    }
}
