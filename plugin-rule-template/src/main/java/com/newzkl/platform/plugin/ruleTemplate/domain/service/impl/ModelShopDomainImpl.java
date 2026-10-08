package com.newzkl.platform.plugin.ruleTemplate.domain.service.impl;

import cn.hutool.core.collection.CollectionUtil;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.newzkl.platform.plugin.ruleTemplate.model.query.StoreStyleQuery;
import com.newzkl.platform.plugin.ruleTemplate.domain.repository.ModelShopRepository;
import com.newzkl.platform.plugin.ruleTemplate.domain.repository.StoreStyleRepository;
import com.newzkl.platform.plugin.ruleTemplate.model.entity.StoreStyleDTO;
import com.newzkl.platform.base.common.core.model.enums.CommonEnum;
import com.newzkl.platform.base.common.core.model.exception.BaseErrorCode;
import com.newzkl.platform.base.common.core.model.exception.PlatformException;
import com.newzkl.platform.base.common.core.utils.common.TransferUtils;
import com.newzkl.platform.base.common.ddd.model.enums.audit.AuditEnum;
import com.newzkl.platform.base.common.ddd.model.enums.store.StoreStyleEnum;
import com.newzkl.platform.plugin.ruleTemplate.domain.service.ModelShopDomain;
import com.newzkl.platform.plugin.ruleTemplate.model.entity.ModelShopDTO;
import com.newzkl.platform.plugin.ruleTemplate.model.entity.ModelStyleContentInfo;
import com.newzkl.platform.plugin.ruleTemplate.model.query.ModelShopQuery;
import com.newzkl.platform.plugin.ruleTemplate.model.req.ApplyModelShopReq;
import com.newzkl.platform.plugin.ruleTemplate.model.req.AuditModelShopReq;
import com.newzkl.platform.plugin.ruleTemplate.model.req.ModelShopUpdateReq;
import com.newzkl.platform.plugin.ruleTemplate.model.res.ModelShopRes;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

/**
 * @author niu
 * @description:
 * @date 2024/4/7 16:13
 */
@Service
public class ModelShopDomainImpl implements ModelShopDomain {

    @Autowired
    private ModelShopRepository modelShopRepository;
    /**
     * 门店样式仓储(本仓 StoreStyle 端口)
     */
    @Autowired
    private StoreStyleRepository storeStyleRepository;

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void applyModelShop(ApplyModelShopReq req) {
        String styleCode = req.getStyleCode();
        StoreStyleDTO sourceStyle = storeStyleRepository.detail(styleCode);
        if (sourceStyle == null) {
            throw new IllegalArgumentException("源门店样式不存在");
        }
        ModelShopQuery query = new ModelShopQuery();
        query.setStyleCode(styleCode);
        ModelShopDTO modelShop = modelShopRepository.detail(query);
        if (modelShop == null) {
            //新增样板店
            modelShop = new ModelShopDTO();
            modelShop.setSourceStyleCode(styleCode);
        } else {
            throw new PlatformException(BaseErrorCode.PARAM, "已经申请审核样板店的样式无法再次申请");
        }

        ModelStyleContentInfo contentInfo = TransferUtils.transfer(sourceStyle, ModelStyleContentInfo.class);
        modelShop.setModelStyleContentInfo(contentInfo);
        modelShop.setModelShopName(req.getModelShopName());
        modelShop.setModelDescription(req.getModelDescription());
        modelShop.setAuditState(AuditEnum.State.AUDITING);
        modelShop.setAuditInfo(null);
        modelShop.setState(CommonEnum.YesOrNo.YES);
        modelShopRepository.save(modelShop);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void auditModelShop(AuditModelShopReq req) {
        // 1. 通过ID查询样板店
        ModelShopDTO modelShop = modelShopRepository.detail(req.getId());
        if (modelShop == null) {
            throw new IllegalArgumentException("样板店不存在");
        }

        // 2. 更新审核状态
        modelShop.setAuditState(req.getAuditState());
        modelShop.setAuditInfo(req.getAuditInfo());

        // 3. 审核通过，存储源样式信息并创建新的样板店样式
        if (AuditEnum.State.SUCCESS == req.getAuditState()) {
            // 查询源门店样式
            StoreStyleDTO sourceStyle = storeStyleRepository.detail(modelShop.getStyleCode());
            if (sourceStyle == null) {
                throw new IllegalArgumentException("源门店样式不存在");
            }

            // 创建新的门店样式（样板店样式）
            StoreStyleDTO newStyle = TransferUtils.transfer(sourceStyle, StoreStyleDTO.class);
            newStyle.setId(null);
            newStyle.setState(StoreStyleEnum.State.ENABLE);
            newStyle.setModelShopId(modelShop.getId());
            newStyle.setCreatorId(modelShop.getCreatorId());
            newStyle.setExecutor(modelShop.getExecutor());
            newStyle.setIsModelShop(CommonEnum.YesOrNo.YES);
            storeStyleRepository.create(newStyle);
            // 更新样板店的样式编码为新样式
            modelShop.setStyleCode(newStyle.getStyleCode());
        }
        // 统一更新样板店
        modelShopRepository.save(modelShop);
    }

    @Override
    public Page<ModelShopRes> queryModelShopPage(ModelShopQuery query) {
        Page<ModelShopRes> page = modelShopRepository.page(query);
        //填充模板数据
        List<ModelShopRes> records = page.getRecords();
        List<String> styleCodeList = page.getRecords().stream().map(ModelShopRes::getStyleCode).collect(Collectors.toList());
        if (CollectionUtil.isNotEmpty(styleCodeList)) {
            StoreStyleQuery storeStyleQuery = new StoreStyleQuery();
            storeStyleQuery.resetQueryList();
            storeStyleQuery.setStyleCodeList(styleCodeList);
            List<StoreStyleDTO> storeStyleList = storeStyleRepository.storeStylePage(storeStyleQuery).getRecords();
            if (CollectionUtil.isNotEmpty(storeStyleList)) {
                Map<String, StoreStyleDTO> map = storeStyleList.stream().collect(Collectors.toMap(StoreStyleDTO::getStyleCode, item -> item));
                records.forEach(item -> {
                    item.setStoreStyle(map.get(item.getStyleCode()));
                });
            }
        }
        return page;
    }

    @Override
    public void deleteModelShop(Long id) {
        modelShopRepository.delete(id);
    }

    @Override
    public void updateModelShop(ModelShopUpdateReq req) {
        ModelShopQuery modelShopQuery = new ModelShopQuery();
        modelShopQuery.setStyleCode(req.getStyleCode());
        ModelShopDTO modelShopDTO = modelShopRepository.detail(modelShopQuery);
        modelShopDTO.setState(req.getState());
        modelShopRepository.save(modelShopDTO);
    }
}
