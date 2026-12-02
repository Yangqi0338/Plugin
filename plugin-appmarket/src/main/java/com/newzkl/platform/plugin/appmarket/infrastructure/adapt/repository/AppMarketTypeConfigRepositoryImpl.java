package com.newzkl.platform.plugin.appmarket.infrastructure.adapt.repository;

import com.newzkl.platform.base.common.core.mybatis.support.RepositorySupport;
import com.newzkl.platform.base.common.core.utils.common.TransferUtils;
import com.newzkl.platform.plugin.appmarket.domain.adapt.repository.AppMarketTypeConfigRepository;
import com.newzkl.platform.plugin.appmarket.infrastructure.dao.AppMarketTypeConfigDAO;
import com.newzkl.platform.plugin.appmarket.infrastructure.entity.AppMarketTypeConfigDO;
import com.newzkl.platform.plugin.appmarket.model.dto.AppMarketTypeConfigDTO;
import com.newzkl.platform.plugin.appmarket.model.enums.AppMarketEnum;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Repository;

/**
 * 应用类型基础配置仓储实现
 *
 * @author noah
 */
@Repository
@RequiredArgsConstructor
public class AppMarketTypeConfigRepositoryImpl extends RepositorySupport implements AppMarketTypeConfigRepository {

    private final AppMarketTypeConfigDAO appMarketTypeConfigDAO;

    @Override
    public AppMarketTypeConfigDTO getByAppType(AppMarketEnum.AppType appType) {
        return TransferUtils.transfer(appMarketTypeConfigDAO.selectByAppType(appType), AppMarketTypeConfigDTO.class);
    }

    @Override
    public Long save(AppMarketTypeConfigDTO config) {
        AppMarketTypeConfigDO configDO = TransferUtils.transfer(config, AppMarketTypeConfigDO.class);
        appMarketTypeConfigDAO.insert(configDO);
        return configDO.getId();
    }

    @Override
    public int update(AppMarketTypeConfigDTO config) {
        return appMarketTypeConfigDAO.updateById(TransferUtils.transfer(config, AppMarketTypeConfigDO.class));
    }
}
