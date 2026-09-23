package com.newzkl.platform.plugin.ruleTemplate.application.service.impl;

import cn.hutool.core.util.StrUtil;
import com.newzkl.platform.base.biz.store.domain.adapt.api.DistributionApi;
import com.newzkl.platform.base.biz.store.domain.store.service.StoreDomain;
import com.newzkl.platform.base.biz.store.model.store.entity.Store;
import com.newzkl.platform.plugin.ruleTemplate.model.entity.ModelShopDTO;
import com.newzkl.platform.base.common.core.model.exception.PlatformException;
import com.newzkl.platform.base.common.ddd.model.auth.SecurityUtils;
import com.newzkl.platform.plugin.ruleTemplate.application.service.ModelShopService;
import com.newzkl.platform.plugin.ruleTemplate.domain.service.ModelShopDomain;
import com.newzkl.platform.plugin.ruleTemplate.domain.service.StoreStyleDomain;
import com.newzkl.platform.plugin.ruleTemplate.model.entity.StoreStyleDTO;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.HashSet;
import java.util.Set;
import java.util.stream.Collectors;

/**
 * 样板店应用服务实现
 *
 * @author niu
 */
@Service
@RequiredArgsConstructor
public class ModelShopServiceImpl implements ModelShopService {

    private final StoreDomain storeDomain;
    private final StoreStyleDomain storeStyleDomain;
    private final ModelShopDomain modelShopDomain;
    private final DistributionApi distributionApi;

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void useModelShop(String styleCode) {
        Store store = storeDomain.store(SecurityUtils.getAccountId());
        if (store == null) {
            throw new PlatformException(-1, "门店不存在");
        }
        disposeOldModelShop(store);
        if (styleCode == null) {
            handleCancelModelShop(store);
            return;
        }
        handleApplyModelShop(store, styleCode);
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
//        modelShopDomain.updateUseStoreNum(targetStyleCode, 1);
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

    private void disposeOldModelShop(Store store) {
        if (store.getModelShopId() != null && store.getStyleCode() != null) {
            ModelShopDTO modelShop = modelShopDomain.queryById(store.getModelShopId());
//            if (modelShop != null) {
//                modelShopDomain.updateUseStoreNum(modelShop.getStyleCode(), -1);
//            }
            storeStyleDomain.deleteCopyStyle(store.getStyleCode());
        }
    }
}