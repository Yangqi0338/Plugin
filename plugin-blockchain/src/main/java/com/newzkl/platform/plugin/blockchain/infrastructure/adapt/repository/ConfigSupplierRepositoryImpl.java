package com.newzkl.platform.plugin.blockchain.infrastructure.adapt.repository;

import com.newzkl.platform.base.common.core.mybatis.support.RepositorySupport;
import com.newzkl.platform.plugin.blockchain.domain.adapt.repository.ConfigSupplierRepository;
import com.newzkl.platform.plugin.blockchain.infrastructure.dao.ConfigSupplierDAO;
import com.newzkl.platform.plugin.blockchain.infrastructure.entity.ConfigSupplierDO;
import com.newzkl.platform.plugin.blockchain.model.query.ConfigSupplierQuery;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Repository;
import org.springframework.transaction.annotation.Transactional;

/**
 * {@code ConfigSupplierRepository} 的仓储实现
 *
 * <p>upsert 照 {@code ConfigChannelRepositoryImpl} 先例: 按供应商 exists 则整行覆盖更新,
 * 否则新增</p>
 */
@RequiredArgsConstructor
@Repository
public class ConfigSupplierRepositoryImpl extends RepositorySupport implements ConfigSupplierRepository {

    private final ConfigSupplierDAO configSupplierDAO;

    @Override
    public ConfigSupplierDO queryBySupplierId(Long supplierId) {
        ConfigSupplierQuery query = new ConfigSupplierQuery();
        query.setSupplierId(supplierId);
        return configSupplierDAO.selectOne(configSupplierDAO.getLw(query));
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void save(ConfigSupplierDO configSupplierDO) {
        ConfigSupplierQuery query = new ConfigSupplierQuery();
        query.setSupplierId(configSupplierDO.getSupplierId());
        if (configSupplierDAO.exists(configSupplierDAO.getLw(query))) {
            configSupplierDAO.update(configSupplierDO, configSupplierDAO.getLw(query));
        } else {
            configSupplierDAO.insert(configSupplierDO);
        }
    }
}
