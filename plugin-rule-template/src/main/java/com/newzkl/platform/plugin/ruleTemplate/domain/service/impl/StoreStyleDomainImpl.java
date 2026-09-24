package com.newzkl.platform.plugin.ruleTemplate.domain.service.impl;

import cn.hutool.core.collection.CollUtil;
import cn.hutool.core.util.StrUtil;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.newzkl.platform.base.common.core.model.enums.CommonEnum;
import com.newzkl.platform.base.common.core.model.exception.BaseErrorCode;
import com.newzkl.platform.base.common.core.model.exception.PlatformException;
import com.newzkl.platform.base.common.ddd.model.enums.account.AccountEnum;
import com.newzkl.platform.base.common.core.model.properties.SysProperties;
import com.newzkl.platform.base.common.core.utils.generator.BusinessType;
import com.newzkl.platform.base.common.core.utils.generator.BusinessCodeUtil;
import com.newzkl.platform.base.common.ddd.model.enums.account.AccountEnum;
import com.newzkl.platform.base.common.ddd.model.enums.store.StoreStyleEnum;
import com.newzkl.platform.plugin.ruleTemplate.model.entity.StoreStyleDTO;
import com.newzkl.platform.plugin.ruleTemplate.model.req.StoreStyleCreateReq;
import com.newzkl.platform.plugin.ruleTemplate.model.query.ModelShopQuery;
import com.newzkl.platform.plugin.ruleTemplate.model.query.StoreStyleQuery;
import com.newzkl.platform.plugin.ruleTemplate.model.req.StoreStyleUpdateReq;
import com.newzkl.platform.plugin.ruleTemplate.model.res.StoreStyleRes;
import com.newzkl.platform.plugin.ruleTemplate.domain.repository.StoreStyleRepository;
import com.newzkl.platform.plugin.ruleTemplate.domain.repository.ModelShopRepository;
import com.newzkl.platform.plugin.ruleTemplate.model.entity.ModelShopDTO;
import com.newzkl.platform.base.common.ddd.model.auth.SecurityUtils;

import com.newzkl.platform.base.common.core.utils.common.TransferUtils;
import com.newzkl.platform.plugin.ruleTemplate.domain.service.StoreStyleDomain;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * 门店样式
 */
@Service
@RequiredArgsConstructor
public class StoreStyleDomainImpl implements StoreStyleDomain {

    private final StoreStyleRepository storeStyleRepository;
    private final ModelShopRepository modelShopRepository;

    @Override
    public Page<StoreStyleRes> storeStylePage(StoreStyleQuery query) {
        return TransferUtils.transferPage(storeStyleRepository.storeStylePage(query), StoreStyleRes.class);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void create(StoreStyleCreateReq req) {
        StoreStyleDTO storeStyle = TransferUtils.transfer(req, StoreStyleDTO::new);
        storeStyle.setStyleCode(BusinessCodeUtil.generate(BusinessType.STORE_STYLE));
        // 设置创建人ID和数据端
        Long creatorId = SecurityUtils.getAccountId();
        storeStyle.setCreatorId(creatorId);
        storeStyle.setClient(SecurityUtils.getClient());
        
        // 如果传入了样板店ID，则基于样板店样式生成
        if (req.getModelShopId() != null) {
            ModelShopQuery modelShopQuery = new ModelShopQuery();
            modelShopQuery.setId(req.getModelShopId());
            ModelShopDTO modelShop = modelShopRepository.queryByModelShop(modelShopQuery);
            if (modelShop == null) {
                throw new PlatformException(BaseErrorCode.PARAM, "样板店不存在");
            }
            // 查询样板店对应的门店样式
            StoreStyleDTO sourceStyle = storeStyleRepository.getByStyleCode(modelShop.getStyleCode());
            if (sourceStyle == null) {
                throw new PlatformException(BaseErrorCode.PARAM, "样板店样式不存在");
            }
            // 复制样式内容
            storeStyle.setEssentialColour(sourceStyle.getEssentialColour());
            storeStyle.setAuxiliaryColor(sourceStyle.getAuxiliaryColor());
            storeStyle.setPackageDescribe(sourceStyle.getPackageDescribe());
            storeStyle.setStyleContent(sourceStyle.getStyleContent());
            storeStyle.setGoodsIdListStr(sourceStyle.getGoodsIdListStr());
            storeStyle.setPreviewImage(sourceStyle.getPreviewImage());
            storeStyle.setPageType(sourceStyle.getPageType());
            storeStyle.setModelShopId(modelShop.getId());
            storeStyle.setModelShopName(modelShop.getModelShopName());
        }
        
        // 默认设置为启用状态
        storeStyle.setState(StoreStyleEnum.State.ENABLE);
        storeStyleRepository.create(storeStyle);

        // 根据样板店创建，维护样板店门店数
        if (storeStyle.getModelShopId() != null) {
            modelShopRepository.incrementNum(storeStyle.getModelShopId(), 1, 0);
        }
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void updateByCode(StoreStyleUpdateReq req) {
        StoreStyleDTO storeStyle = TransferUtils.transfer(req, StoreStyleDTO::new);
        storeStyleRepository.update(storeStyle);
    }

    @Override
    public StoreStyleDTO getOneselfStyle(String storeStyle) {
        return storeStyleRepository.getOneselfStyle(storeStyle);
    }

    @Override
    public void deleteCopyStyle(String styleCode) {
        storeStyleRepository.deleteCopyStyle(styleCode);
    }

    @Override
    public StoreStyleDTO copyStyle(String styleCode) {
        StoreStyleDTO storeStyle = getDefaultStyle(styleCode);
        if (storeStyle == null) {
            throw new PlatformException(BaseErrorCode.PARAM, "无效模板");
        }
        StoreStyleDTO copyStyle = TransferUtils.transfer(storeStyle, StoreStyleDTO.class);
        copyStyle.setStyleCode(null);
        copyStyle.setGoodsIdListStr(null);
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
            query.setState(StoreStyleEnum.State.ENABLE);
        }
        StoreStyleDTO storeStyle = CollUtil.getFirst(storeStyleRepository.storeStylePage(query).getRecords());
        return storeStyle;
    }

    @Override
    public StoreStyleDTO getByStyleCode(String styleCode) {
        return storeStyleRepository.getByStyleCode(styleCode);
    }

}