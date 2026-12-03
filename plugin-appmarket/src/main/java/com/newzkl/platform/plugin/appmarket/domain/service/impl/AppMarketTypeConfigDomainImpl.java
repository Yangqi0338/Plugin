package com.newzkl.platform.plugin.appmarket.domain.service.impl;

import cn.hutool.core.util.StrUtil;
import com.newzkl.platform.base.common.core.model.exception.BaseErrorCode;
import com.newzkl.platform.base.common.core.model.exception.ThrowsException;
import com.newzkl.platform.base.common.ddd.model.enums.market.FissionEnum;
import com.newzkl.platform.plugin.appmarket.domain.adapt.repository.AppMarketTypeConfigRepository;
import com.newzkl.platform.plugin.appmarket.domain.service.AppMarketTypeConfigDomain;
import com.newzkl.platform.plugin.appmarket.domain.service.support.AppMarketRatioValidator;
import com.newzkl.platform.plugin.appmarket.model.dto.AppMarketBaseConfig;
import com.newzkl.platform.plugin.appmarket.model.dto.AppMarketRoleAward;
import com.newzkl.platform.plugin.appmarket.model.dto.AppMarketTypeConfigDTO;
import com.newzkl.platform.plugin.appmarket.model.dto.AppMarketTypeDTO;
import com.newzkl.platform.plugin.appmarket.model.enums.AppMarketEnum;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * 应用类型基础配置领域服务实现
 *
 * @author noah
 */
@Service
@RequiredArgsConstructor
public class AppMarketTypeConfigDomainImpl implements AppMarketTypeConfigDomain {

    private final AppMarketTypeConfigRepository appMarketTypeConfigRepository;

    @Override
    public List<AppMarketTypeDTO> typeList() {
        List<AppMarketTypeDTO> result = new ArrayList<>();
        for (AppMarketEnum.AppType appType : AppMarketEnum.AppType.values()) {
            AppMarketTypeDTO dto = new AppMarketTypeDTO();
            dto.setAppType(appType);
            AppMarketTypeConfigDTO config = appMarketTypeConfigRepository.getByAppType(appType);
            if (config != null) {
                dto.setBaseConfig(config.getBaseConfig());
            }
            result.add(dto);
        }
        return result;
    }

    @Override
    public AppMarketBaseConfig baseConfig(AppMarketEnum.AppType appType) {
        if (appType == null) {
            return null;
        }
        AppMarketTypeConfigDTO config = appMarketTypeConfigRepository.getByAppType(appType);
        return config == null ? null : config.getBaseConfig();
    }

    @Override
    public AppMarketBaseConfig baseConfig(Integer appTypeCode) {
        AppMarketEnum.AppType appType = AppMarketEnum.AppType.of(appTypeCode);
        ThrowsException.isNull(appType, BaseErrorCode.PARAM, "未知应用类型:" + appTypeCode);
        return baseConfig(appType);
    }

    @Override
    public void saveBaseConfig(Integer appTypeCode, AppMarketBaseConfig baseConfig) {
        AppMarketEnum.AppType appType = AppMarketEnum.AppType.of(appTypeCode);
        ThrowsException.isNull(appType, BaseErrorCode.PARAM, "未知应用类型:" + appTypeCode);
        ThrowsException.isNull(baseConfig, BaseErrorCode.PARAM, "基础配置不能为空");
        BigDecimal ratio = baseConfig.getMonthlyDividendRatio();
        ThrowsException.isNull(ratio, BaseErrorCode.PARAM, "月度分红比例不能为空");
        AppMarketRatioValidator.validatePercent(ratio, "月度分红比例");
        if (ratio.compareTo(BigDecimal.ZERO) > 0) {
            ThrowsException.isTrue(StrUtil.isBlank(baseConfig.getDividendAwardName()),
                    BaseErrorCode.PARAM, "月度分红比例大于 0 时奖励名称不能为空");
            ThrowsException.isNull(baseConfig.getDividendCondition(),
                    BaseErrorCode.PARAM, "月度分红比例大于 0 时分红条件不能为空");
        }
        baseConfig.setRoleAwards(normalizeRoleAwards(baseConfig.getRoleAwards()));
        AppMarketTypeConfigDTO existing = appMarketTypeConfigRepository.getByAppType(appType);
        if (existing == null) {
            AppMarketTypeConfigDTO config = new AppMarketTypeConfigDTO();
            config.setAppType(appType);
            config.setBaseConfig(baseConfig);
            appMarketTypeConfigRepository.save(config);
            return;
        }
        existing.setBaseConfig(baseConfig);
        appMarketTypeConfigRepository.update(existing);
    }

    /**
     * 校验角色奖项配置并按角色编码升序归一
     *
     * @param roleAwards 角色奖项配置
     * @return 按角色编码升序排列的配置
     */
    private List<AppMarketRoleAward> normalizeRoleAwards(List<AppMarketRoleAward> roleAwards) {
        ThrowsException.isNull(roleAwards, BaseErrorCode.PARAM, "角色奖项配置不能为空");
        ThrowsException.isTrue(roleAwards.size() != FissionEnum.Role.values().length,
                BaseErrorCode.PARAM, "角色奖项配置必须为" + FissionEnum.Role.values().length + "项");
        Map<Integer, String> awardNameByRole = new HashMap<>();
        for (AppMarketRoleAward item : roleAwards) {
            ThrowsException.isNull(item, BaseErrorCode.PARAM, "角色奖项项不能为空");
            ThrowsException.isNull(item.getRole(), BaseErrorCode.PARAM, "角色编码不能为空");
            ThrowsException.isTrue(awardNameByRole.containsKey(item.getRole().getCode()),
                    BaseErrorCode.PARAM, "角色编码重复:" + item.getRole().getCode());
            awardNameByRole.put(item.getRole().getCode(), item.getAwardName());
        }
        List<AppMarketRoleAward> normalized = new ArrayList<>();
        for (FissionEnum.Role role : FissionEnum.Role.values()) {
            AppMarketRoleAward item = new AppMarketRoleAward();
            item.setRole(role);
            item.setAwardName(awardNameByRole.get(role.getCode()));
            normalized.add(item);
        }
        return normalized;
    }
}
