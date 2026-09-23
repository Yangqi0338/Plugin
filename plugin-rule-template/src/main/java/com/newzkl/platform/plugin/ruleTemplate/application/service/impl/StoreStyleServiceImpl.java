package com.newzkl.platform.plugin.ruleTemplate.application.service.impl;

import cn.hutool.core.util.StrUtil;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.newzkl.platform.base.biz.store.domain.store.service.StoreDomain;
import com.newzkl.platform.base.biz.store.model.store.entity.Store;
import com.newzkl.platform.plugin.ruleTemplate.model.entity.ModelShopDTO;
import com.newzkl.platform.plugin.ruleTemplate.model.res.ModelShopStyleRes;
import com.newzkl.platform.base.common.core.model.exception.PlatformException;
import com.newzkl.platform.base.common.core.model.exception.BaseErrorCode;
import com.newzkl.platform.base.common.core.model.enums.CommonEnum;
import com.newzkl.platform.base.common.ddd.model.auth.SecurityUtils;
import com.newzkl.platform.plugin.ruleTemplate.application.service.StoreStyleService;
import com.newzkl.platform.plugin.ruleTemplate.domain.service.ModelShopDomain;
import com.newzkl.platform.plugin.ruleTemplate.domain.service.StoreStyleDomain;
import com.newzkl.platform.plugin.ruleTemplate.model.entity.StoreStyleDTO;
import com.newzkl.platform.plugin.ruleTemplate.model.query.StoreStyleQuery;
import com.newzkl.platform.plugin.ruleTemplate.model.req.StoreStyleUpdateReq;
import com.newzkl.platform.plugin.ruleTemplate.model.res.StoreStyleRes;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.stream.Collectors;

/**
 * 门店样式应用服务实现
 *
 * @author KC
 */
@Service
@RequiredArgsConstructor
@Slf4j
public class StoreStyleServiceImpl implements StoreStyleService {

    private final StoreStyleDomain storeStyleDomain;
    private final StoreDomain storeDomain;
    private final ModelShopDomain modelShopDomain;

    @Override
    @Transactional(rollbackFor = Exception.class)
    public String copyStyle(String sourceStyleCode) {
        StoreStyleDTO sourceStyle = storeStyleDomain.getByStyleCode(sourceStyleCode);
        if (sourceStyle == null) {
            throw new PlatformException(-1, "源样式不存在");
        }
        StoreStyleDTO newStyle = storeStyleDomain.copyStyle(sourceStyleCode);
        log.info("复制样式成功，源样式编码：{}，新样式编码：{}", sourceStyleCode, newStyle.getStyleCode());
        return newStyle.getStyleCode();
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void deleteStyle(String styleCode) {
        com.newzkl.platform.plugin.ruleTemplate.model.entity.StoreStyleDTO storeStyle = storeStyleDomain.getByStyleCode(styleCode);
        if (storeStyle == null) {
            throw new PlatformException(-1, "样式不存在");
        }
        storeStyleDomain.deleteCopyStyle(styleCode);
        log.info("删除样式成功，样式编码：{}", styleCode);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void publishStyle(String styleCode, boolean publish) {
        StoreStyleDTO storeStyle = storeStyleDomain.getByStyleCode(styleCode);
        if (storeStyle == null) {
            throw new PlatformException(-1, "样式不存在");
        }
        CommonEnum.YesOrNo state = publish ? CommonEnum.YesOrNo.YES : CommonEnum.YesOrNo.NO;
        // 发布时检查同一渠道商下是否已有其他启用的门店样式
        if (state == CommonEnum.YesOrNo.YES) {
            StoreStyleQuery query = new StoreStyleQuery();
            query.setChannelId(storeStyle.getChannelId());
            query.setState(CommonEnum.YesOrNo.YES);
            Page<StoreStyleRes> page = storeStyleDomain.storeStylePage(query);
            boolean hasOther = page.getRecords().stream()
                    .anyMatch(s -> !s.getStyleCode().equals(styleCode));
            if (hasOther) {
                throw new PlatformException(BaseErrorCode.PARAM, "该渠道商下已有启用的门店样式，不能重复发布");
            }
        }
        // 更新状态
        StoreStyleUpdateReq updateReq = new StoreStyleUpdateReq();
        updateReq.setStyleCode(styleCode);
        updateReq.setState(state);
        storeStyleDomain.updateByCode(updateReq);
        log.info("发布样式成功，样式编码：{}，发布状态：{}", styleCode, publish);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void useStyle(String styleCode) {
        StoreStyleDTO storeStyle = storeStyleDomain.getByStyleCode(styleCode);
        if (storeStyle == null) {
            throw new PlatformException(-1, "样式不存在");
        }
        // 检查同一渠道商下是否有其他已发布的样式，有则下线
        StoreStyleQuery query = new StoreStyleQuery();
        query.setChannelId(storeStyle.getChannelId());
        query.setState(CommonEnum.YesOrNo.YES);
        Page<StoreStyleRes> page = storeStyleDomain.storeStylePage(query);
        for (StoreStyleRes res : page.getRecords()) {
            if (!res.getStyleCode().equals(styleCode)) {
                // 下线其他样式
                StoreStyleUpdateReq downReq = new StoreStyleUpdateReq();
                downReq.setStyleCode(res.getStyleCode());
                downReq.setState(CommonEnum.YesOrNo.NO);
                storeStyleDomain.updateByCode(downReq);
            }
        }
        // 发布当前样式
        StoreStyleUpdateReq upReq = new StoreStyleUpdateReq();
        upReq.setStyleCode(styleCode);
        upReq.setState(CommonEnum.YesOrNo.YES);
        storeStyleDomain.updateByCode(upReq);
        log.info("使用样式成功，样式编码：{}", styleCode);
    }

    private void disposeOldModelShop(Store store) {
        if (store.getModelShopId() != null && store.getStyleCode() != null) {
            ModelShopDTO modelShop = modelShopDomain.queryById(store.getModelShopId());
            // 删除旧的复制样式
            storeStyleDomain.deleteCopyStyle(store.getStyleCode());
        }
    }

    private void handleCancelModelShop(Store store) {
        storeDomain.cancelModelShop();
        store.setModelShopId(null);
        StoreStyleDTO storeStyle = storeStyleDomain.copyStyle(null);
        store.setStyleCode(storeStyle.getStyleCode());
        storeDomain.storeUpdate(store);
    }

    private void handleApplyModelShop(Store store, String targetStyleCode) {
        Set<Long> goodIdList = new HashSet<>();
        ModelShopDTO targetModelShop = modelShopDomain.queryByStyleCode(targetStyleCode);
        if (targetModelShop == null) {
            throw new IllegalArgumentException("样板店不存在: " + targetStyleCode);
        }
        modelShopDomain.updateTotalUseStoreNum(store.getId(), targetModelShop.getId());
        store.setModelShopId(targetModelShop.getId());
        StoreStyleDTO oneselfStyle = storeStyleDomain.getOneselfStyle(targetStyleCode);
        if (oneselfStyle == null) {
            StoreStyleDTO copiedStyle = storeStyleDomain.copyStyle(targetStyleCode);
            store.setStyleCode(copiedStyle.getStyleCode());
            if (copiedStyle.getGoodsIdListStr() != null) {
                goodIdList = StrUtil.split(copiedStyle.getGoodsIdListStr(), ",").stream()
                        .map(Long::valueOf).collect(Collectors.toSet());
            }
        } else {
            store.setStyleCode(oneselfStyle.getStyleCode());
            goodIdList = StrUtil.split(oneselfStyle.getGoodsIdListStr(), ",").stream()
                    .map(Long::valueOf).collect(Collectors.toSet());
        }
        storeDomain.storeUpdate(store);
    }

    @Override
    public List<ModelShopStyleRes> queryStoreStyleList(StoreStyleQuery query) {
        List<StoreStyleRes> result = new ArrayList<>();
        
        // 查询渠道商自己的样式
        Page<StoreStyleRes> page = storeStyleDomain.storeStylePage(query);
        if (page != null && page.getRecords() != null) {
            result.addAll(page.getRecords());
        }
        
        // 查询可用的样板店样式
        return modelShopDomain.queryModelShopList();
    }

    @Override
    public StoreStyleDTO getModelShopStyle() {
        return storeStyleDomain.getDefaultStyle(null);
    }
}