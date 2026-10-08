package com.newzkl.platform.plugin.ruleTemplate.domain.service.impl;

import cn.hutool.core.collection.CollUtil;
import cn.hutool.core.util.StrUtil;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.newzkl.platform.plugin.ruleTemplate.model.entity.StoreStyleDTO;
import com.newzkl.platform.plugin.ruleTemplate.model.query.StoreStyleQuery;
import com.newzkl.platform.plugin.ruleTemplate.model.req.StoreStyleReq;
import com.newzkl.platform.plugin.ruleTemplate.model.res.StoreStyleAppRes;
import com.newzkl.platform.plugin.ruleTemplate.model.res.StoreStyleRes;
import com.newzkl.platform.base.common.core.model.enums.CommonEnum;
import com.newzkl.platform.base.common.core.model.exception.BaseErrorCode;
import com.newzkl.platform.base.common.core.model.exception.PlatformException;
import com.newzkl.platform.base.common.core.model.exception.ThrowsException;
import com.newzkl.platform.base.common.core.utils.common.TransferUtils;
import com.newzkl.platform.base.common.ddd.model.auth.SecurityUtils;
import com.newzkl.platform.base.common.ddd.model.enums.store.StoreStyleEnum;
import com.newzkl.platform.plugin.ruleTemplate.domain.repository.ModelShopRepository;
import com.newzkl.platform.plugin.ruleTemplate.domain.repository.StoreStyleRepository;
import com.newzkl.platform.plugin.ruleTemplate.domain.service.AppPageDomain;
import com.newzkl.platform.plugin.ruleTemplate.domain.service.StoreStyleDomain;
import com.newzkl.platform.plugin.ruleTemplate.model.entity.ModelShopDTO;
import com.newzkl.platform.plugin.ruleTemplate.model.query.ModelShopQuery;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.ArrayList;
import java.util.List;

/**
 * 门店样式
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class StoreStyleDomainImpl implements StoreStyleDomain {

    private final StoreStyleRepository storeStyleRepository;
    private final ModelShopRepository modelShopRepository;
    private final AppPageDomain appPageDomain;

    @Override
    public Page<StoreStyleRes> storeStylePage(StoreStyleQuery query) {
        return TransferUtils.transferPage(storeStyleRepository.storeStylePage(query), StoreStyleRes.class);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public StoreStyleDTO create(StoreStyleReq req) {
        StoreStyleDTO storeStyle = TransferUtils.transfer(req, StoreStyleDTO::new);
        storeStyle.setClient(SecurityUtils.getClient());

        // 如果传入了样板店ID，则基于样板店样式生成
        if (req.getModelShopId() != null) {
            ModelShopQuery modelShopQuery = new ModelShopQuery();
            modelShopQuery.setId(req.getModelShopId());
            ModelShopDTO modelShop = modelShopRepository.detail(modelShopQuery);
            if (modelShop == null) {
                throw new PlatformException(BaseErrorCode.PARAM, "样板店不存在");
            }
            storeStyle.setModelShopId(modelShop.getId());
            storeStyle.setModelShopName(modelShop.getModelShopName());
        }

        // 默认设置为启用状态
        storeStyle.setState(StoreStyleEnum.State.ENABLE);
        StoreStyleDTO styleDTO = storeStyleRepository.create(storeStyle);

        // 根据样板店创建，维护样板店门店数
        if (storeStyle.getModelShopId() != null) {
            modelShopRepository.incrementNum(storeStyle.getModelShopId(), 1, 0);
        }

        // isInit=YES 仅建样式, 不做页面路由关联(D7)
        if (req.getIsInit() == CommonEnum.YesOrNo.YES) {
            return storeStyle;
        }
        linkAppPage(storeStyle, req.getPageId(), req.getRelationStyleCode());
        return styleDTO;
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void updateByCode(StoreStyleReq req) {
        StoreStyleDTO storeStyle = TransferUtils.transfer(req, StoreStyleDTO::new);
        storeStyleRepository.update(storeStyle);
        // 修改同样承担页面路由关联(无条件调用, D7)
        linkAppPage(storeStyle, req.getPageId(), req.getRelationStyleCode());
    }

    /**
     * 页面路由关联通用方法(create/updateByCode 共用)
     *
     * <p>按 pageId 空否新建/修改 AppPage 并回写 styleCode; relationStyleCode 非空时,
     * 把解析出的页面路由 id 与本样式 code 判重附到关联样式的 pageRouteIdList/pageStyleCodeList;
     * 两者皆空时无关联诉求, 直接跳过</p>
     */
    private void linkAppPage(StoreStyleDTO style, Long pageId, String relationStyleCode) {
        if (pageId == null && StrUtil.isBlank(relationStyleCode)) {
            return;
        }
        Long resolvedPageId = appPageDomain.saveOrUpdateStyleCode(pageId, style.getStyleCode(), style.getStyleName());
        if (StrUtil.isBlank(relationStyleCode)) {
            return;
        }
        StoreStyleDTO relationStyle = storeStyleRepository.detail(relationStyleCode);
        if (relationStyle == null) {
            throw new PlatformException(BaseErrorCode.PARAM, "关联样式不存在");
        }
        List<Long> routeIdList = relationStyle.getPageRouteIdList() == null
                ? new ArrayList<>() : new ArrayList<>(relationStyle.getPageRouteIdList());
        List<String> styleCodeList = relationStyle.getPageStyleCodeList() == null
                ? new ArrayList<>() : new ArrayList<>(relationStyle.getPageStyleCodeList());
        boolean changed = false;
        if (resolvedPageId != null && !routeIdList.contains(resolvedPageId)) {
            routeIdList.add(resolvedPageId);
            changed = true;
        }
        if (!styleCodeList.contains(style.getStyleCode())) {
            styleCodeList.add(style.getStyleCode());
            changed = true;
        }
        if (!changed) {
            return;
        }
        StoreStyleDTO relationUpdate = new StoreStyleDTO();
        relationUpdate.setStyleCode(relationStyleCode);
        relationUpdate.setPageRouteIdList(routeIdList);
        relationUpdate.setPageStyleCodeList(styleCodeList);
        storeStyleRepository.update(relationUpdate);
    }

    @Override
    public void delete(String styleCode) {
        StoreStyleQuery query = new StoreStyleQuery();
        query.setStyleCode(styleCode);
        query.setStateNot(StoreStyleEnum.State.DISABLE);
        int effectRow = storeStyleRepository.delete(query);
        ThrowsException.isTrue(effectRow <=0, BaseErrorCode.PARAM, "样式不存在或未禁用");
        log.info("删除样式成功，样式编码：{}", styleCode);
    }

    @Override
    public StoreStyleDTO copyStyle(String styleCode) {
        StoreStyleDTO storeStyle = getDefaultStyle(styleCode);
        if (storeStyle == null) {
            throw new PlatformException(BaseErrorCode.PARAM, "无效模板");
        }
        StoreStyleDTO copyStyle = TransferUtils.transfer(storeStyle, StoreStyleDTO.class);
        copyStyle.setStyleCode(null);
        copyStyle.setIsModelShop(CommonEnum.YesOrNo.NO);
        copyStyle.setState(StoreStyleEnum.State.ENABLE);
        copyStyle.setClient(SecurityUtils.getClient());
        copyStyle.clear();
        storeStyleRepository.create(copyStyle);
        // 根据样板店创建，维护样板店门店数
        if (copyStyle.getModelShopId() != null) {
            modelShopRepository.incrementNum(storeStyle.getModelShopId(), 1, 0);
        }
        return copyStyle;
    }

    @Override
    public StoreStyleDTO getDefaultStyle(String styleCode) {
        StoreStyleQuery query = new StoreStyleQuery();
        query.setStyleCode(styleCode);
        query.resetQuerySingle();
        if (StrUtil.isEmpty(styleCode)) {
            // 获取默认样式
            query.setState(StoreStyleEnum.State.DEFAULT);
        } else {
            query.setState(StoreStyleEnum.State.ACTIVE);
        }
        return CollUtil.getFirst(storeStyleRepository.storeStylePage(query).getRecords());
    }

    @Override
    public StoreStyleDTO getByStyleCode(String styleCode) {
        return storeStyleRepository.detail(styleCode);
    }

    @Override
    public List<StoreStyleAppRes> queryStoreStyleAppList(StoreStyleQuery query) {
        query.setIsModelShop(CommonEnum.YesOrNo.NO);
        query.resetQueryList();
        Page<StoreStyleDTO> page = storeStyleRepository.storeStylePage(query);
        return TransferUtils.transfers(page.getRecords(), StoreStyleAppRes::new, (dto, res)-> {
            res.setInUse(dto.getState() == StoreStyleEnum.State.ACTIVE);
        });
    }
}
