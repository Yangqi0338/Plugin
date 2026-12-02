package com.newzkl.platform.plugin.appmarket.domain.service.impl;

import cn.hutool.core.collection.CollUtil;
import cn.hutool.core.util.StrUtil;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.newzkl.platform.base.common.core.model.exception.BaseErrorCode;
import com.newzkl.platform.base.common.core.model.exception.ThrowsException;
import com.newzkl.platform.base.common.core.model.money.Money;
import com.newzkl.platform.plugin.appmarket.domain.adapt.repository.AppMarketActivityGoodsRepository;
import com.newzkl.platform.plugin.appmarket.domain.adapt.repository.AppMarketActivityRepository;
import com.newzkl.platform.plugin.appmarket.domain.service.AppMarketActivityDomain;
import com.newzkl.platform.plugin.appmarket.domain.service.AppMarketTypeConfigDomain;
import com.newzkl.platform.plugin.appmarket.model.dto.AppMarketActivityConfig;
import com.newzkl.platform.plugin.appmarket.model.dto.AppMarketActivityDTO;
import com.newzkl.platform.plugin.appmarket.model.dto.AppMarketActivityGoodsDTO;
import com.newzkl.platform.plugin.appmarket.model.dto.CciLevelRatio;
import com.newzkl.platform.plugin.appmarket.model.enums.AppMarketEnum;
import com.newzkl.platform.plugin.appmarket.model.query.AppMarketActivityQuery;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

/**
 * 应用活动领域服务实现
 *
 * @author noah
 */
@Service
@RequiredArgsConstructor
public class AppMarketActivityDomainImpl implements AppMarketActivityDomain {

    private final AppMarketActivityRepository appMarketActivityRepository;
    private final AppMarketActivityGoodsRepository appMarketActivityGoodsRepository;
    private final AppMarketTypeConfigDomain appMarketTypeConfigDomain;

    @Override
    @Transactional(rollbackFor = Exception.class)
    public Long create(Integer appTypeCode, String name, Integer statusCode, AppMarketActivityConfig detailConfig) {
        AppMarketEnum.AppType appType = AppMarketEnum.AppType.of(appTypeCode);
        ThrowsException.isNull(appType, BaseErrorCode.PARAM, "未知应用类型:" + appTypeCode);
        ThrowsException.isTrue(StrUtil.isBlank(name), BaseErrorCode.PARAM, "活动名称不能为空");
        AppMarketEnum.Status status = resolveStatus(statusCode, AppMarketEnum.Status.ENABLED);
        AppMarketActivityConfig validatedConfig = validateAndNormalize(detailConfig);
        List<Long> goodsIds = extractGoodsIds(validatedConfig);
        AppMarketActivityDTO activity = new AppMarketActivityDTO();
        activity.setAppType(appType);
        activity.setName(name);
        activity.setStatus(status);
        activity.setDetailConfig(validatedConfig);
        Long activityId = appMarketActivityRepository.save(activity);
        saveGoods(activityId, goodsIds);
        return activityId;
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void update(Long id, Integer appTypeCode, String name, Integer statusCode, AppMarketActivityConfig detailConfig) {
        AppMarketActivityDTO existing = appMarketActivityRepository.get(id);
        ThrowsException.isNull(existing, BaseErrorCode.NODATA, "应用活动");
        if (appTypeCode != null) {
            AppMarketEnum.AppType appType = AppMarketEnum.AppType.of(appTypeCode);
            ThrowsException.isNull(appType, BaseErrorCode.PARAM, "未知应用类型:" + appTypeCode);
            ThrowsException.isTrue(appType != existing.getAppType(), BaseErrorCode.PARAM, "活动应用类型不可修改");
        }
        ThrowsException.isTrue(StrUtil.isBlank(name), BaseErrorCode.PARAM, "活动名称不能为空");
        AppMarketActivityConfig validatedConfig = validateAndNormalize(detailConfig);
        List<Long> goodsIds = extractGoodsIds(validatedConfig);
        existing.setName(name);
        existing.setStatus(resolveStatus(statusCode, existing.getStatus()));
        existing.setDetailConfig(validatedConfig);
        appMarketActivityRepository.update(existing);
        appMarketActivityGoodsRepository.deleteByActivityId(id);
        saveGoods(id, goodsIds);
    }

    @Override
    public Page<AppMarketActivityDTO> page(AppMarketActivityQuery query) {
        Page<AppMarketActivityDTO> page = appMarketActivityRepository.page(query);
        List<AppMarketActivityDTO> records = page.getRecords();
        List<Long> activityIds = records.stream()
                .filter(record -> record.getDetailConfig() != null)
                .map(AppMarketActivityDTO::getId)
                .toList();
        if (activityIds.isEmpty()) {
            return page;
        }
        Map<Long, List<Long>> goodsIdsByActivity = new HashMap<>();
        for (AppMarketActivityGoodsDTO row : appMarketActivityGoodsRepository.listByActivityIds(activityIds)) {
            goodsIdsByActivity.computeIfAbsent(row.getActivityId(), key -> new ArrayList<>()).add(row.getGoodsId());
        }
        for (AppMarketActivityDTO record : records) {
            if (record.getDetailConfig() != null) {
                record.getDetailConfig().setStoreGoodsIds(
                        goodsIdsByActivity.getOrDefault(record.getId(), new ArrayList<>()));
            }
        }
        return page;
    }

    @Override
    public AppMarketActivityDTO detail(Long id) {
        AppMarketActivityDTO activity = appMarketActivityRepository.get(id);
        ThrowsException.isNull(activity, BaseErrorCode.NODATA, "应用活动");
        activity.setBaseConfig(appMarketTypeConfigDomain.baseConfig(activity.getAppType()));
        if (activity.getDetailConfig() != null) {
            activity.getDetailConfig().setStoreGoodsIds(
                    appMarketActivityGoodsRepository.listGoodsIdsByActivityId(id));
        }
        return activity;
    }

    /**
     * 解析目标状态
     *
     * @param statusCode 状态编码, 可空
     * @param defaultStatus 编码为空时的默认状态
     * @return 状态
     */
    private AppMarketEnum.Status resolveStatus(Integer statusCode, AppMarketEnum.Status defaultStatus) {
        if (statusCode == null) {
            return defaultStatus;
        }
        AppMarketEnum.Status status = AppMarketEnum.Status.of(statusCode);
        ThrowsException.isNull(status, BaseErrorCode.PARAM, "未知活动状态:" + statusCode);
        return status;
    }

    /**
     * 校验并归一化通用详细配置
     *
     * @param config 详细配置, 可空
     * @return 归一化后的配置
     */
    private AppMarketActivityConfig validateAndNormalize(AppMarketActivityConfig config) {
        if (config == null) {
            return null;
        }
        ThrowsException.isTrue(CollUtil.isNotEmpty(config.getUnknownFields()), BaseErrorCode.PARAM,
                "未知配置字段:" + config.getUnknownFields().keySet());
        validateRatio(config.getCciRatio(), "CCI比例");
        validateRatio(config.getDirectCommissionRatio(), "直推分佣比例");
        validateThreshold(config.getThresholdAmount());
        validateCciRatioList(config.getCciRatioList());
        normalizeGoodsIds(config);
        return config;
    }

    /**
     * 校验 0-1 比例
     *
     * @param ratio 比例, 可空
     * @param fieldName 字段名
     */
    private void validateRatio(BigDecimal ratio, String fieldName) {
        if (ratio == null) {
            return;
        }
        ThrowsException.isTrue(ratio.compareTo(BigDecimal.ZERO) < 0 || ratio.compareTo(BigDecimal.ONE) > 0,
                BaseErrorCode.PARAM, fieldName + "需在 0-1 之间");
    }

    /**
     * 校验门槛金额
     *
     * @param thresholdAmount 门槛金额, 可空
     */
    private void validateThreshold(Money thresholdAmount) {
        if (thresholdAmount == null) {
            return;
        }
        ThrowsException.isTrue(thresholdAmount.getCent() < 0, BaseErrorCode.PARAM, "门槛金额不能小于 0");
    }

    /**
     * 校验 CCI 多级比例
     *
     * @param cciRatioList 多级比例列表, 可空
     */
    private void validateCciRatioList(List<CciLevelRatio> cciRatioList) {
        if (cciRatioList == null) {
            return;
        }
        Set<Integer> levels = new HashSet<>();
        for (CciLevelRatio item : cciRatioList) {
            ThrowsException.isNull(item, BaseErrorCode.PARAM, "CCI 等级配置不能为空");
            ThrowsException.isNull(item.getLevel(), BaseErrorCode.PARAM, "CCI 等级不能为空");
            ThrowsException.isTrue(item.getLevel() < 0, BaseErrorCode.PARAM, "CCI 等级不能为负");
            ThrowsException.isTrue(!levels.add(item.getLevel()), BaseErrorCode.PARAM,
                    "CCI 等级重复:" + item.getLevel());
            ThrowsException.isNull(item.getRatio(), BaseErrorCode.PARAM, "CCI 等级比例不能为空");
            validateRatio(item.getRatio(), "CCI 等级比例");
        }
    }

    /**
     * 商品集合去重保序
     *
     * @param config 详细配置
     */
    private void normalizeGoodsIds(AppMarketActivityConfig config) {
        List<Long> goodsIds = config.getStoreGoodsIds();
        if (goodsIds == null) {
            return;
        }
        Set<Long> deduped = new LinkedHashSet<>();
        for (Long goodsId : goodsIds) {
            ThrowsException.isNull(goodsId, BaseErrorCode.PARAM, "活动商品ID不能为空");
            deduped.add(goodsId);
        }
        config.setStoreGoodsIds(new ArrayList<>(deduped));
    }

    /**
     * 从详细配置中取出商品集合
     *
     * <p>商品关系落独立关系表, JSON 配置不持久化该字段</p>
     *
     * @param config 归一化后的详细配置, 可空
     * @return 商品ID集, 无则空列表
     */
    private List<Long> extractGoodsIds(AppMarketActivityConfig config) {
        if (config == null) {
            return List.of();
        }
        List<Long> goodsIds = config.getStoreGoodsIds();
        config.setStoreGoodsIds(null);
        return goodsIds == null ? List.of() : goodsIds;
    }

    /**
     * 批量保存活动商品关系
     *
     * @param activityId 活动ID
     * @param goodsIds 商品ID集
     */
    private void saveGoods(Long activityId, List<Long> goodsIds) {
        if (CollUtil.isEmpty(goodsIds)) {
            return;
        }
        List<AppMarketActivityGoodsDTO> rows = new ArrayList<>();
        for (Long goodsId : goodsIds) {
            AppMarketActivityGoodsDTO row = new AppMarketActivityGoodsDTO();
            row.setActivityId(activityId);
            row.setGoodsId(goodsId);
            rows.add(row);
        }
        appMarketActivityGoodsRepository.batchSave(rows);
    }
}
