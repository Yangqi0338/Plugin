package com.newzkl.platform.plugin.ruleTemplate.domain.service.impl;

import cn.hutool.core.collection.CollectionUtil;
import com.newzkl.platform.base.common.core.model.exception.BaseErrorCode;
import com.newzkl.platform.base.common.core.model.exception.PlatformException;
import com.newzkl.platform.base.common.ddd.model.enums.store.StoreStyleEnum;
import com.newzkl.platform.plugin.ruleTemplate.model.entity.ModelStyleInfo;
import com.newzkl.platform.plugin.ruleTemplate.model.entity.ModelStyleContentInfo;
import cn.hutool.core.date.DateTime;
import cn.hutool.core.util.ObjectUtil;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.newzkl.platform.base.common.core.model.enums.CommonEnum;
import com.newzkl.platform.base.common.core.utils.generator.BusinessCodeUtil;
import com.newzkl.platform.base.common.core.utils.generator.BusinessType;
import com.newzkl.platform.base.common.ddd.model.auth.SecurityUtils;
import com.newzkl.platform.base.common.ddd.model.enums.audit.AuditEnum;
import com.newzkl.platform.base.common.ddd.model.enums.finance.BIEnum;
import com.newzkl.platform.plugin.ruleTemplate.model.entity.ModelShopDTO;
import com.newzkl.platform.plugin.ruleTemplate.model.query.ModelShopDataQuery;
import com.newzkl.platform.plugin.ruleTemplate.model.req.ApplyModelShopReq;
import com.newzkl.platform.plugin.ruleTemplate.model.req.AuditModelShopReq;
import com.newzkl.platform.plugin.ruleTemplate.model.req.ModelShopUpdateReq;
import com.newzkl.platform.plugin.ruleTemplate.model.query.ModelShopQuery;
import com.newzkl.platform.plugin.ruleTemplate.model.res.ModelShopDataRes;
import com.newzkl.platform.plugin.ruleTemplate.model.res.ModelShopStyleRes;
import com.newzkl.platform.plugin.ruleTemplate.model.res.ModelShopRes;
import com.newzkl.platform.plugin.ruleTemplate.domain.repository.ModelShopRepository;
import com.newzkl.platform.base.biz.store.model.store.entity.StoreDTO;
import com.newzkl.platform.plugin.ruleTemplate.model.entity.StoreStyleDTO;
import com.newzkl.platform.base.biz.store.domain.adapt.repository.StoreRepository;

import com.newzkl.platform.base.common.core.utils.common.TransferUtils;
import com.newzkl.platform.plugin.ruleTemplate.domain.repository.StoreStyleRepository;
import com.newzkl.platform.plugin.ruleTemplate.domain.service.ModelShopDomain;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.*;
import java.util.function.Function;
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
    @Autowired
    private StoreStyleRepository storeStyleRepository;
    @Autowired
    private StoreRepository storeRepository;

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void applyModelShop(ApplyModelShopReq req) {
        StoreStyleDTO sourceStyle = storeStyleRepository.getByStyleCode(req.getStyleCode());
        if (sourceStyle == null) {
            throw new IllegalArgumentException("源门店样式不存在");
        }
        ModelShopQuery query = new ModelShopQuery();
        query.setCreatorId(SecurityUtils.getAccountId());
        query.setStyleCode(req.getStyleCode());
        ModelShopDTO modelShop = modelShopRepository.queryByModelShop(query);
        if (modelShop == null) {
            //新增样板店
            modelShop = new ModelShopDTO();
            modelShop.setAuditState(AuditEnum.State.AUDITING);
            modelShop.setModelShopName(req.getModelShopName());
            modelShop.setModelDescription(req.getModelDescription());
            modelShop.setStyleCode(req.getStyleCode());
            modelShop.setState(CommonEnum.YesOrNo.YES);
            modelShop.setModelStyleInfo(TransferUtils.transfer(sourceStyle, ModelStyleInfo.class));
            modelShop.setModelStyleContentInfo(TransferUtils.transfer(sourceStyle, ModelStyleContentInfo.class));
            modelShopRepository.create(modelShop);
        } else if (AuditEnum.State.FAIL == modelShop.getAuditState()) {
            modelShop.setId(modelShop.getId());
            modelShop.setAuditState(AuditEnum.State.AUDITING);
            modelShop.setAuditInfo(null);
            modelShop.setModelStyleInfo(TransferUtils.transfer(sourceStyle, ModelStyleInfo.class));
            modelShop.setModelStyleContentInfo(TransferUtils.transfer(sourceStyle, ModelStyleContentInfo.class));
            modelShopRepository.update(modelShop);
        } else {
            throw new PlatformException(BaseErrorCode.PARAM, "已经申请审核样板店的样式无法再次申请");
        }
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void auditModelShop(AuditModelShopReq req) {
        // 1. 通过ID查询样板店
        ModelShopQuery query = new ModelShopQuery();
        query.setId(req.getId());
        ModelShopDTO modelShop = modelShopRepository.queryByModelShop(query);
        if (modelShop == null) {
            throw new IllegalArgumentException("样板店不存在");
        }

        // 2. 更新审核状态
        modelShop.setAuditState(req.getAuditState());
        modelShop.setAuditInfo(req.getAuditInfo());

        // 3. 审核通过，存储源样式信息并创建新的样板店样式
        if (AuditEnum.State.SUCCESS == req.getAuditState()) {
            // 查询源门店样式
            StoreStyleDTO sourceStyle = storeStyleRepository.getByStyleCode(modelShop.getStyleCode());
            if (sourceStyle == null) {
                throw new IllegalArgumentException("源门店样式不存在");
            }

            // 创建新的门店样式（样板店样式）
            StoreStyleDTO newStyle = TransferUtils.transfer(sourceStyle, StoreStyleDTO.class);
            newStyle.setId(null);
            newStyle.setStyleCode(BusinessCodeUtil.generate(BusinessType.STORE_STYLE));
            newStyle.setIsModelShop(CommonEnum.YesOrNo.YES);
            newStyle.setState(StoreStyleEnum.State.ENABLE);
            newStyle.setModelShopId(modelShop.getId());
            newStyle.setCreatorId(modelShop.getCreatorId());
            newStyle.setExecutor(modelShop.getExecutor());
            storeStyleRepository.create(newStyle);
            // 更新样板店的样式编码为新样式
            modelShop.setStyleCode(newStyle.getStyleCode());
        }
        // 统一更新样板店
        modelShopRepository.update(modelShop);
    }

    @Override
    public Page<ModelShopRes> queryModelShopPage(ModelShopQuery req) {
        Page<ModelShopRes> page = modelShopRepository.queryModelShopPage(req);
        //填充模板数据
        List<ModelShopRes> records = page.getRecords();
        List<String> styleCodeList = page.getRecords().stream().map(ModelShopRes::getStyleCode).collect(Collectors.toList());
        if (CollectionUtil.isNotEmpty(styleCodeList)) {
            List<StoreStyleDTO> storeStyleList = storeStyleRepository.getByStoreStyleList(styleCodeList);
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
    public ModelShopDataRes modelShopData(ModelShopDataQuery query) {
        ModelShopQuery modelShop = new ModelShopQuery();
        modelShop.setId(query.getModelShopId());
        // 查询样板店基本信息
        ModelShopDataRes shopDataRes = TransferUtils.transfer(
                modelShopRepository.queryByModelShop(modelShop),
                ModelShopDataRes::new
        );

        if (shopDataRes == null) {
            return null;
        }

        // 根据维度计算时间范围
        Date endTime = new Date();
        DateTime startTime = BIEnum.Dimension.findStartTime(query.getDimension(), endTime);

        if (startTime == null) {
            return shopDataRes;
        }

//        LocalDateTime startDateTime = LocalDateTime.ofInstant(startTime.toInstant(), ZoneId.systemDefault());
//        LocalDateTime endDateTime = LocalDateTime.ofInstant(endTime.toInstant(), ZoneId.systemDefault());

//        // 按天统计支付订单数量
//        List<ModeShopDataSummary> payOrderSummary = modelShopOrderRecordRepository
//                .countPayOrderByDay(query.getModelShopId(), startDateTime, endDateTime);
//        shopDataRes.setPayOrderSummary(payOrderSummary);
//
//        // 按天统计支付订单金额
//        List<ModeShopDataSummary> payAmountSummary = modelShopOrderRecordRepository
//                .sumPayAmountByDay(query.getModelShopId(), startDateTime, endDateTime);
//        shopDataRes.setPayAmountSummary(payAmountSummary);
//
//        // 按天统计新增使用门店数量
//        List<ModeShopDataSummary> useSummary = modelShopUseRecordRepository
//                .countNewStoreByDay(query.getModelShopId(), startDateTime, endDateTime);
//        shopDataRes.setUseSummary(useSummary);

        return shopDataRes;
    }

    @Override
    public List<ModelShopStyleRes> queryModelShopList() {
        List<ModelShopStyleRes> modelShopStyleVOList = new ArrayList<>();

        // 添加已上线的样板店
        ModelShopQuery query = new ModelShopQuery();
        query.setAuditState(AuditEnum.State.SUCCESS);
        query.setState(CommonEnum.YesOrNo.YES);
        List<ModelShopDTO> modelShops = modelShopRepository.queryByModelShopList(query);
        if (CollectionUtil.isNotEmpty(modelShops)) {
            modelShopStyleVOList.addAll(TransferUtils.transfers(modelShops, ModelShopStyleRes::new));
        }

        if (modelShopStyleVOList.isEmpty()) {
            return modelShopStyleVOList;
        }

        // 批量查询样式信息
        List<String> styleCodeList = modelShopStyleVOList.stream()
                .map(ModelShopStyleRes::getStyleCode)
                .filter(Objects::nonNull)
                .distinct()
                .collect(Collectors.toList());
        List<StoreStyleDTO> storeStyleList = storeStyleRepository.getByStoreStyleList(styleCodeList);
        Map<String, StoreStyleDTO> styleMap = CollectionUtil.isEmpty(storeStyleList)
                ? Collections.emptyMap()
                : storeStyleList.stream().collect(Collectors.toMap(StoreStyleDTO::getStyleCode, Function.identity(), (a, b) -> a));

        // 查询当前登录用户的门店
        StoreDTO storeDTO = storeRepository.storeByChannelId(SecurityUtils.getAccountId());
        Long storeModelShopId = (storeDTO != null) ? storeDTO.getStyleInfo().getId() : null;

        // 填充样式数据及使用状态
        modelShopStyleVOList.forEach(item -> {
            StoreStyleDTO storeStyle = styleMap.get(item.getStyleCode());
            if (storeStyle != null) {
                item.setStyleContent(storeStyle.getStyleContent());
                item.setGoodsIdListStr(storeStyle.getGoodsIdListStr());
                item.setPreviewImage(storeStyle.getPreviewImage());
            }
            if (ObjectUtil.equals(item.getId(), storeModelShopId)) {
                item.setInUse(true);
            }
        });

        return modelShopStyleVOList;
    }

    @Override
    public void deleteModelShop(Long id) {
        modelShopRepository.deleteModelShop(id);
    }

    @Override
    public void updateModelShop(ModelShopUpdateReq req) {
        ModelShopQuery modelShopQuery = new ModelShopQuery();
        modelShopQuery.setStyleCode(req.getStyleCode());
        ModelShopDTO modelShopDTO = modelShopRepository.queryByModelShop(modelShopQuery);
        modelShopDTO.setState(req.getState());
        modelShopRepository.update(modelShopDTO);
    }
}