package com.newzkl.platform.plugin.appmarket.domain.service.impl;

import cn.hutool.core.collection.CollUtil;
import cn.hutool.core.util.StrUtil;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.newzkl.platform.base.common.core.model.enums.CommonEnum;
import com.newzkl.platform.base.common.core.model.exception.BaseErrorCode;
import com.newzkl.platform.base.common.core.model.exception.ThrowsException;
import com.newzkl.platform.base.common.core.utils.common.TransferUtils;
import com.newzkl.platform.base.common.ddd.model.enums.market.FissionEnum;
import com.newzkl.platform.plugin.appmarket.domain.adapt.api.AppMarketStoreApi;
import com.newzkl.platform.plugin.appmarket.domain.adapt.repository.AppMarketAppGoodsRepository;
import com.newzkl.platform.plugin.appmarket.domain.adapt.repository.AppMarketAppRepository;
import com.newzkl.platform.plugin.appmarket.domain.adapt.repository.AppMarketRewardRuleTemplateRepository;
import com.newzkl.platform.plugin.appmarket.domain.service.AppMarketAppDomain;
import com.newzkl.platform.plugin.appmarket.domain.service.AppMarketTypeConfigDomain;
import com.newzkl.platform.plugin.appmarket.domain.service.support.AppMarketRatioValidator;
import com.newzkl.platform.plugin.appmarket.model.dto.AppMarketAppDTO;
import com.newzkl.platform.plugin.appmarket.model.dto.AppMarketAppDetailConfig;
import com.newzkl.platform.plugin.appmarket.model.dto.AppMarketAppGoodsDTO;
import com.newzkl.platform.plugin.appmarket.model.dto.AppMarketAppListDTO;
import com.newzkl.platform.plugin.appmarket.model.dto.AppMarketRewardRuleRef;
import com.newzkl.platform.plugin.appmarket.model.dto.AppMarketRewardRuleTemplateConfig;
import com.newzkl.platform.plugin.appmarket.model.dto.AppMarketRewardRuleTemplateDTO;
import com.newzkl.platform.plugin.appmarket.model.dto.AppMarketRewardScopeConfig;
import com.newzkl.platform.plugin.appmarket.model.dto.AppMarketRightsConfig;
import com.newzkl.platform.plugin.appmarket.model.dto.AppMarketRoleReward;
import com.newzkl.platform.plugin.appmarket.model.enums.AppMarketEnum;
import com.newzkl.platform.plugin.appmarket.model.query.AppMarketAppQuery;
import com.newzkl.platform.plugin.appmarket.model.query.AppMarketStorePageQuery;
import com.newzkl.platform.plugin.appmarket.model.res.AppMarketStoreRes;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashSet;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

/**
 * 应用市场应用领域服务实现
 *
 * @author noah
 */
@Service
@RequiredArgsConstructor
public class AppMarketAppDomainImpl implements AppMarketAppDomain {

    private final AppMarketAppRepository appMarketAppRepository;
    private final AppMarketAppGoodsRepository appMarketAppGoodsRepository;
    private final AppMarketTypeConfigDomain appMarketTypeConfigDomain;
    private final AppMarketRewardRuleTemplateRepository appMarketRewardRuleTemplateRepository;
    private final AppMarketStoreApi appMarketStoreApi;

    @Override
    @Transactional(rollbackFor = Exception.class)
    public Long create(Integer appTypeCode, String name, String description, Integer statusCode,
                       LocalDateTime effectiveTime, AppMarketAppDetailConfig detailConfig) {
        AppMarketEnum.AppType appType = AppMarketEnum.AppType.of(appTypeCode);
        ThrowsException.isNull(appType, BaseErrorCode.PARAM, "未知应用类型:" + appTypeCode);
        ThrowsException.isTrue(StrUtil.isBlank(name), BaseErrorCode.PARAM, "应用名称不能为空");
        ThrowsException.isNull(effectiveTime, BaseErrorCode.PARAM, "生效时间不能为空");
        CommonEnum.YesOrNo status = resolveStatus(statusCode, CommonEnum.YesOrNo.YES);
        AppMarketAppDetailConfig validatedConfig = validateAndNormalize(detailConfig);
        ThrowsException.isNull(appMarketTypeConfigDomain.baseConfig(appType),
                BaseErrorCode.PARAM, "请先配置应用类型基础配置:" + appType.getValue());
        if (appType == AppMarketEnum.AppType.STORE_COMMISSION_TEMPLATE) {
            ThrowsException.isTrue(appMarketAppRepository.existsByAppType(appType),
                    BaseErrorCode.PARAM, "店铺分佣模板已存在");
        }
        List<AppMarketAppGoodsDTO> goodsRows = extractGoods(validatedConfig);
        AppMarketAppDTO app = new AppMarketAppDTO();
        app.setAppType(appType);
        app.setName(name);
        app.setDescription(description);
        app.setStatus(status);
        app.setEffectiveTime(effectiveTime);
        app.setDetailConfig(validatedConfig);
        Long appId = appMarketAppRepository.save(app);
        saveGoods(appId, goodsRows);
        return appId;
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void update(Long id, Integer appTypeCode, String name, String description, Integer statusCode,
                       LocalDateTime effectiveTime, AppMarketAppDetailConfig detailConfig) {
        AppMarketAppDTO existing = appMarketAppRepository.get(id);
        ThrowsException.isNull(existing, BaseErrorCode.NODATA, "应用市场应用");
        if (appTypeCode != null) {
            AppMarketEnum.AppType appType = AppMarketEnum.AppType.of(appTypeCode);
            ThrowsException.isNull(appType, BaseErrorCode.PARAM, "未知应用类型:" + appTypeCode);
            ThrowsException.isTrue(appType != existing.getAppType(), BaseErrorCode.PARAM, "应用类型不可修改");
        }
        ThrowsException.isTrue(StrUtil.isBlank(name), BaseErrorCode.PARAM, "应用名称不能为空");
        ThrowsException.isNull(effectiveTime, BaseErrorCode.PARAM, "生效时间不能为空");
        AppMarketAppDetailConfig validatedConfig = validateAndNormalize(detailConfig);
        List<AppMarketAppGoodsDTO> goodsRows = extractGoods(validatedConfig);
        existing.setName(name);
        existing.setDescription(description);
        existing.setStatus(resolveStatus(statusCode, existing.getStatus()));
        existing.setEffectiveTime(effectiveTime);
        existing.setDetailConfig(validatedConfig);
        appMarketAppRepository.update(existing);
        appMarketAppGoodsRepository.deleteByAppId(id);
        saveGoods(id, goodsRows);
    }

    @Override
    public Page<AppMarketAppListDTO> page(AppMarketAppQuery query) {
        return TransferUtils.transferPage(appMarketAppRepository.page(query), AppMarketAppListDTO.class);
    }

    @Override
    public AppMarketAppDTO detail(Long id) {
        AppMarketAppDTO app = appMarketAppRepository.get(id);
        ThrowsException.isNull(app, BaseErrorCode.NODATA, "应用市场应用");
        app.setBaseConfig(appMarketTypeConfigDomain.baseConfig(app.getAppType()));
        if (app.getDetailConfig() != null) {
            fillGoods(app.getDetailConfig(), appMarketAppGoodsRepository.listByAppId(id));
            normalizeStoreScopeOnRead(app.getDetailConfig());
        }
        return app;
    }

    @Override
    public Page<AppMarketStoreRes> pageStores(AppMarketStorePageQuery query) {
        return appMarketStoreApi.pageStores(query);
    }

    /**
     * 详情返回前归一门店范围
     *
     * <p>旧配置缺省按全部范围返回; 全部范围不返回残留门店列表</p>
     *
     * @param config 详细配置
     */
    private void normalizeStoreScopeOnRead(AppMarketAppDetailConfig config) {
        if (config.getStoreScopeType() == null) {
            config.setStoreScopeType(AppMarketEnum.StoreScopeType.ALL);
        }
        if (config.getStoreScopeType() != AppMarketEnum.StoreScopeType.SPECIFIED) {
            config.setStoreIds(new ArrayList<>());
        }
    }

    /**
     * 解析目标状态
     *
     * @param statusCode 状态编码, 可空
     * @param defaultStatus 编码为空时的默认状态
     * @return 状态
     */
    private CommonEnum.YesOrNo resolveStatus(Integer statusCode, CommonEnum.YesOrNo defaultStatus) {
        if (statusCode == null) {
            return defaultStatus;
        }
        CommonEnum.YesOrNo status = CommonEnum.YesOrNo.getByCode(statusCode);
        ThrowsException.isNull(status, BaseErrorCode.PARAM, "未知应用状态:" + statusCode);
        return status;
    }

    /**
     * 校验并归一化应用详细配置
     *
     * <p>不按 appType 做玩法差异校验, 只校验配置本身是否合规; 玩法差异由运营配置表达</p>
     *
     * @param config 详细配置
     * @return 归一化后的配置
     */
    private AppMarketAppDetailConfig validateAndNormalize(AppMarketAppDetailConfig config) {
        ThrowsException.isNull(config, BaseErrorCode.PARAM, "应用详细配置不能为空");
        validateUnknownFields(config.getUnknownFields(), "应用详细配置");
        validateCommon(config);
        validateRewardScopes(config);
        return config;
    }

    /**
     * 校验公共配置
     *
     * @param config 详细配置
     */
    private void validateCommon(AppMarketAppDetailConfig config) {
        ThrowsException.isNull(config.getSettlementTime(), BaseErrorCode.PARAM, "分佣结算时间不能为空");
        validateRefundRestrictions(config.getRefundRestrictions());
        validateStoreScope(config);
    }

    /**
     * 校验退款限制
     *
     * @param restrictions 退款限制列表, 可空
     */
    private void validateRefundRestrictions(List<AppMarketEnum.RefundRestriction> restrictions) {
        if (restrictions == null) {
            return;
        }
        int maxRefundRestrictions = AppMarketEnum.RefundRestriction.values().length;
        ThrowsException.isTrue(restrictions.size() > maxRefundRestrictions,
                BaseErrorCode.PARAM, "退款限制最多 " + maxRefundRestrictions + " 项");
        Set<AppMarketEnum.RefundRestriction> unique = new HashSet<>();
        for (AppMarketEnum.RefundRestriction restriction : restrictions) {
            ThrowsException.isNull(restriction, BaseErrorCode.PARAM, "退款限制不能为空");
            ThrowsException.isTrue(!unique.add(restriction), BaseErrorCode.PARAM,
                    "退款限制重复:" + restriction.getValue());
        }
    }

    /**
     * 校验并归一门店配置范围
     *
     * <p>缺省归一为全部范围; 全部范围携带门店拒绝; 指定门店去重保序并校验存在;
     * 线下门店为预留形态, 本期保存拒绝; 全部范围写入空列表以清除历史门店</p>
     *
     * @param config 详细配置
     */
    private void validateStoreScope(AppMarketAppDetailConfig config) {
        AppMarketEnum.StoreScopeType scopeType = config.getStoreScopeType();
        ThrowsException.isTrue(scopeType == AppMarketEnum.StoreScopeType.OFFLINE,
                BaseErrorCode.PARAM, "线下门店范围暂不支持");
        if (scopeType == null || scopeType == AppMarketEnum.StoreScopeType.ALL) {
            ThrowsException.isTrue(CollUtil.isNotEmpty(config.getStoreIds()), BaseErrorCode.PARAM,
                    "全部范围不能配置门店");
            config.setStoreScopeType(AppMarketEnum.StoreScopeType.ALL);
            config.setStoreIds(new ArrayList<>());
            return;
        }
        List<Long> storeIds = config.getStoreIds();
        ThrowsException.isTrue(CollUtil.isEmpty(storeIds), BaseErrorCode.PARAM,
                "指定门店范围门店列表不能为空");
        List<Long> normalized = normalizeIds(storeIds, "门店");
        Set<Long> existing = appMarketStoreApi.existingStoreIds(normalized);
        List<Long> missing = normalized.stream()
                .filter(storeId -> !existing.contains(storeId))
                .toList();
        ThrowsException.isTrue(!missing.isEmpty(), BaseErrorCode.PARAM, "门店不存在:" + missing);
        config.setStoreIds(normalized);
    }

    /**
     * 校验作用域权益配置
     *
     * @param scope 奖励作用域
     * @param right 是否启用权益
     */
    private void validateRights(AppMarketRewardScopeConfig scope, boolean right) {
        List<AppMarketRightsConfig> rights = scope.getRights();
        if (!right) {
            ThrowsException.isTrue(CollUtil.isNotEmpty(rights), BaseErrorCode.PARAM,
                    "未启用权益时不能配置权益");
            return;
        }
        ThrowsException.isTrue(CollUtil.isEmpty(rights), BaseErrorCode.PARAM, "权益配置不能为空");
        Set<AppMarketEnum.RightsType> rightTypes = new HashSet<>();
        for (AppMarketRightsConfig item : rights) {
            ThrowsException.isNull(item, BaseErrorCode.PARAM, "权益配置不能为空");
            ThrowsException.isNull(item.getRightType(), BaseErrorCode.PARAM, "权益类型不能为空");
            ThrowsException.isTrue(!rightTypes.add(item.getRightType()), BaseErrorCode.PARAM,
                    "权益类型重复:" + item.getRightType().getValue());
            validateUnknownFields(item.getUnknownFields(), "权益配置");
        }
    }

    /**
     * 校验奖励作用域
     *
     * @param config 详细配置
     */
    private void validateRewardScopes(AppMarketAppDetailConfig config) {
        List<AppMarketRewardScopeConfig> scopes = config.getRewardScopes();
        ThrowsException.isTrue(CollUtil.isEmpty(scopes), BaseErrorCode.PARAM, "奖励作用域不能为空");
        Set<AppMarketEnum.RewardScopeType> scopeTypes = new HashSet<>();
        for (AppMarketRewardScopeConfig scope : scopes) {
            ThrowsException.isNull(scope, BaseErrorCode.PARAM, "奖励作用域不能为空");
            validateUnknownFields(scope.getUnknownFields(), "奖励作用域");
            AppMarketEnum.RewardScopeType scopeType = scope.getScopeType();
            ThrowsException.isNull(scopeType, BaseErrorCode.PARAM, "奖励作用域类型不能为空");
            ThrowsException.isTrue(!scopeTypes.add(scopeType), BaseErrorCode.PARAM,
                    "奖励作用域类型重复:" + scopeType.getValue());
            validateScopeGoods(scope);
            List<AppMarketEnum.RewardType> rewardTypes = normalizeRewardTypes(scope);
            boolean commission = rewardTypes.contains(AppMarketEnum.RewardType.COMMISSION);
            validateRights(scope, rewardTypes.contains(AppMarketEnum.RewardType.RIGHT));
            ThrowsException.isTrue(!commission && (scope.getRewardRule() != null
                            || CollUtil.isNotEmpty(scope.getRoleRewards())), BaseErrorCode.PARAM,
                    "未启用分佣时不能配置分佣规则或角色奖励");
            if (!commission) {
                continue;
            }
            ThrowsException.isNull(scope.getRewardRule(), BaseErrorCode.PARAM,
                    "启用分佣时奖励作用域必须配置分佣规则");
            if (CollUtil.isNotEmpty(scope.getRoleRewards())) {
                validateRoleRewards(scope.getRoleRewards());
            }
            resolveRewardRule(scope);
        }
    }

    /**
     * 校验模板作用域商品
     *
     * @param scope 奖励作用域
     */
    private void validateScopeGoods(AppMarketRewardScopeConfig scope) {
        if (scope.getScopeType() == AppMarketEnum.RewardScopeType.GOODS) {
            ThrowsException.isTrue(CollUtil.isEmpty(scope.getStoreGoodsIds()), BaseErrorCode.PARAM,
                    "指定商品作用域商品不能为空");
            scope.setStoreGoodsIds(normalizeIds(scope.getStoreGoodsIds(), "指定商品"));
            return;
        }
        ThrowsException.isTrue(CollUtil.isNotEmpty(scope.getStoreGoodsIds()), BaseErrorCode.PARAM,
                "普通/授权作用域不能配置商品");
        scope.setStoreGoodsIds(null);
    }

    /**
     * 归一化作用域奖励类型
     *
     * @param scope 奖励作用域
     * @return 归一化后的奖励类型
     */
    private List<AppMarketEnum.RewardType> normalizeRewardTypes(AppMarketRewardScopeConfig scope) {
        List<AppMarketEnum.RewardType> types = scope.getRewardTypes();
        ThrowsException.isTrue(CollUtil.isEmpty(types), BaseErrorCode.PARAM, "奖励类型不能为空");
        Set<AppMarketEnum.RewardType> unique = new LinkedHashSet<>();
        for (AppMarketEnum.RewardType type : types) {
            ThrowsException.isNull(type, BaseErrorCode.PARAM, "奖励类型不能为空");
            unique.add(type);
        }
        List<AppMarketEnum.RewardType> normalized = new ArrayList<>(unique);
        scope.setRewardTypes(normalized);
        return normalized;
    }

    /**
     * 校验角色奖励
     *
     * <p>角色集合与数量由运营配置, 代码不限制固定角色; 空列表表示该作用域不配置角色奖励</p>
     *
     * @param roleRewards 角色奖励列表
     */
    private void validateRoleRewards(List<AppMarketRoleReward> roleRewards) {
        Set<FissionEnum.Role> allowedRoles = new HashSet<>(Arrays.asList(FissionEnum.Role.values()));
        Set<FissionEnum.Role> seen = new HashSet<>();
        for (AppMarketRoleReward roleReward : roleRewards) {
            ThrowsException.isNull(roleReward, BaseErrorCode.PARAM, "角色奖励不能为空");
            ThrowsException.isNull(roleReward.getRole(), BaseErrorCode.PARAM, "角色奖励角色不能为空");
            ThrowsException.isTrue(!allowedRoles.contains(roleReward.getRole()), BaseErrorCode.PARAM,
                    "角色奖励角色非法:" + roleReward.getRole().getCode());
            ThrowsException.isTrue(!seen.add(roleReward.getRole()), BaseErrorCode.PARAM,
                    "角色奖励角色重复:" + roleReward.getRole().getCode());
            validateUnknownFields(roleReward.getUnknownFields(), "角色奖励");
            validateRewardRatio(roleReward.getJindouRatio(), "金豆奖励比例");
            validateRewardRatio(roleReward.getCciRatio(), "CCI奖励比例");
        }
    }

    /**
     * 校验奖励比例
     *
     * @param ratio 比例, 百分数
     * @param fieldName 字段名
     */
    private void validateRewardRatio(BigDecimal ratio, String fieldName) {
        ThrowsException.isNull(ratio, BaseErrorCode.PARAM, fieldName + "不能为空");
        AppMarketRatioValidator.validatePercent(ratio, fieldName);
    }

    /**
     * 解析并生成分佣规则快照
     *
     * @param scope 奖励作用域
     */
    private void resolveRewardRule(AppMarketRewardScopeConfig scope) {
        AppMarketRewardRuleRef rewardRule = scope.getRewardRule();
        validateUnknownFields(rewardRule.getUnknownFields(), "分佣规则");
        ThrowsException.isNull(rewardRule.getTemplateId(), BaseErrorCode.PARAM, "奖励发放规则模板ID不能为空");
        AppMarketRewardRuleTemplateDTO template = appMarketRewardRuleTemplateRepository.get(rewardRule.getTemplateId());
        ThrowsException.isNull(template, BaseErrorCode.PARAM,
                "奖励发放规则模板不存在:" + rewardRule.getTemplateId());
        ThrowsException.isNull(template.getConfig(), BaseErrorCode.PARAM,
                "奖励发放规则模板配置为空:" + rewardRule.getTemplateId());
        rewardRule.setSnapshot(TransferUtils.transfer(template.getConfig(), AppMarketRewardRuleTemplateConfig.class));
    }

    /**
     * ID集合去重保序
     *
     * @param ids ID集
     * @param fieldName 字段名
     * @return 去重后的ID集
     */
    private List<Long> normalizeIds(List<Long> ids, String fieldName) {
        Set<Long> deduped = new LinkedHashSet<>();
        for (Long id : ids) {
            ThrowsException.isNull(id, BaseErrorCode.PARAM, fieldName + "ID不能为空");
            deduped.add(id);
        }
        return new ArrayList<>(deduped);
    }

    /**
     * 校验未知字段
     *
     * @param unknownFields 未知字段
     * @param fieldName 字段名
     */
    private void validateUnknownFields(Map<String, Object> unknownFields, String fieldName) {
        ThrowsException.isTrue(CollUtil.isNotEmpty(unknownFields), BaseErrorCode.PARAM,
                fieldName + "存在未知字段:" + unknownFields.keySet());
    }

    /**
     * 从详细配置中剥离商品集合
     *
     * @param config 归一化后的详细配置
     * @return 商品关系行, appId 待落库后回填
     */
    private List<AppMarketAppGoodsDTO> extractGoods(AppMarketAppDetailConfig config) {
        List<AppMarketAppGoodsDTO> rows = new ArrayList<>();
        if (CollUtil.isEmpty(config.getRewardScopes())) {
            return rows;
        }
        for (AppMarketRewardScopeConfig scope : config.getRewardScopes()) {
            List<Long> goodsIds = scope.getStoreGoodsIds();
            scope.setStoreGoodsIds(null);
            if (scope.getScopeType() != AppMarketEnum.RewardScopeType.GOODS
                    || CollUtil.isEmpty(goodsIds)) {
                continue;
            }
            for (Long goodsId : goodsIds) {
                AppMarketAppGoodsDTO row = new AppMarketAppGoodsDTO();
                row.setGoodsId(goodsId);
                rows.add(row);
            }
        }
        return rows;
    }

    /**
     * 批量保存应用商品关系
     *
     * @param appId 应用ID
     * @param rows 商品关系行
     */
    private void saveGoods(Long appId, List<AppMarketAppGoodsDTO> rows) {
        if (CollUtil.isEmpty(rows)) {
            return;
        }
        for (AppMarketAppGoodsDTO row : rows) {
            row.setAppId(appId);
        }
        appMarketAppGoodsRepository.batchSave(rows);
    }

    /**
     * 从商品关系回填到奖励作用域
     *
     * @param config 详细配置
     * @param rows 商品关系行
     */
    private void fillGoods(AppMarketAppDetailConfig config, List<AppMarketAppGoodsDTO> rows) {
        if (CollUtil.isEmpty(config.getRewardScopes())) {
            return;
        }
        List<Long> goodsIds = rows.stream().map(AppMarketAppGoodsDTO::getGoodsId).toList();
        for (AppMarketRewardScopeConfig scope : config.getRewardScopes()) {
            if (scope.getScopeType() == AppMarketEnum.RewardScopeType.GOODS) {
                scope.setStoreGoodsIds(new ArrayList<>(goodsIds));
            }
        }
    }
}
