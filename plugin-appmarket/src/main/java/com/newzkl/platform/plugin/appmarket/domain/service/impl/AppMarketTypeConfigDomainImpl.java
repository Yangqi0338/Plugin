package com.newzkl.platform.plugin.appmarket.domain.service.impl;

import com.newzkl.platform.base.common.core.model.exception.BaseErrorCode;
import com.newzkl.platform.base.common.core.model.exception.ThrowsException;
import com.newzkl.platform.plugin.appmarket.domain.adapt.repository.AppMarketTypeConfigRepository;
import com.newzkl.platform.plugin.appmarket.domain.service.AppMarketTypeConfigDomain;
import com.newzkl.platform.plugin.appmarket.model.dto.AppMarketBaseConfig;
import com.newzkl.platform.plugin.appmarket.model.dto.AppMarketTypeConfigDTO;
import com.newzkl.platform.plugin.appmarket.model.dto.AppMarketTypeDTO;
import com.newzkl.platform.plugin.appmarket.model.enums.AppMarketEnum;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.List;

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
    public void saveBaseConfig(Integer appTypeCode, AppMarketBaseConfig baseConfig) {
        AppMarketEnum.AppType appType = AppMarketEnum.AppType.of(appTypeCode);
        ThrowsException.isNull(appType, BaseErrorCode.PARAM, "未知应用类型:" + appTypeCode);
        ThrowsException.isNull(baseConfig, BaseErrorCode.PARAM, "基础配置不能为空");
        BigDecimal ratio = baseConfig.getMonthlyDividendRatio();
        ThrowsException.isNull(ratio, BaseErrorCode.PARAM, "月度分红比例不能为空");
        ThrowsException.isTrue(ratio.compareTo(BigDecimal.ZERO) < 0 || ratio.compareTo(BigDecimal.ONE) > 0,
                BaseErrorCode.PARAM, "月度分红比例需在 0-1 之间");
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
}
