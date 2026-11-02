package com.newzkl.platform.plugin.blockchain.infrastructure.adapt.repository;

import cn.hutool.core.util.StrUtil;
import cn.hutool.json.JSONUtil;
import com.newzkl.platform.base.common.core.mybatis.support.RepositorySupport;
import com.newzkl.platform.plugin.blockchain.domain.adapt.repository.ConfigSupplierRepository;
import com.newzkl.platform.plugin.blockchain.facade.model.BlockchainConfigVO;
import com.newzkl.platform.plugin.blockchain.infrastructure.dao.ConfigSupplierDAO;
import com.newzkl.platform.plugin.blockchain.infrastructure.entity.ConfigSupplierDO;
import com.newzkl.platform.plugin.blockchain.model.query.ConfigSupplierQuery;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Repository;
import org.springframework.transaction.annotation.Transactional;

/**
 * {@code ConfigSupplierRepository} 的仓储实现
 *
 * <p>upsert 照 {@code ConfigChannelRepositoryImpl} 先例: 按供应商 exists 则整行覆盖更新,
 * 否则新增; 行内 JSON 解析在本实现收敛, 调用方免重复解析</p>
 */
@Slf4j
@RequiredArgsConstructor
@Repository
public class ConfigSupplierRepositoryImpl extends RepositorySupport implements ConfigSupplierRepository {

    private final ConfigSupplierDAO configSupplierDAO;

    @Override
    public BlockchainConfigVO querySupplierConfig(Long supplierId) {
        BlockchainConfigVO configVO = defaultOffConfig();
        ConfigSupplierDO configSupplierDO = configSupplierDAO.selectOne(configSupplierDAO.getLw(queryOf(supplierId)));
        if (configSupplierDO == null || StrUtil.isBlank(configSupplierDO.getBlockchainConfig())) {
            return configVO;
        }
        try {
            BlockchainConfigVO parsed = JSONUtil.toBean(configSupplierDO.getBlockchainConfig(), BlockchainConfigVO.class);
            if (parsed != null) {
                configVO.setSpuAudit(Boolean.TRUE.equals(parsed.getSpuAudit()));
                configVO.setOrderPay(Boolean.TRUE.equals(parsed.getOrderPay()));
                configVO.setLogisticsDelivery(Boolean.TRUE.equals(parsed.getLogisticsDelivery()));
            }
        } catch (Exception e) {
            // 供应商行 JSON 损坏按默认关继续, 不把读入口打挂
            log.error("供应商区块链配置解析失败, 按全关兜底, supplierId : {}", supplierId, e);
        }
        return configVO;
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void save(Long supplierId, BlockchainConfigVO configVO) {
        ConfigSupplierDO configSupplierDO = new ConfigSupplierDO();
        configSupplierDO.setSupplierId(supplierId);
        configSupplierDO.setBlockchainConfig(JSONUtil.toJsonStr(configVO));
        if (configSupplierDAO.exists(configSupplierDAO.getLw(queryOf(supplierId)))) {
            configSupplierDAO.update(configSupplierDO, configSupplierDAO.getLw(queryOf(supplierId)));
        } else {
            configSupplierDAO.insert(configSupplierDO);
        }
    }

    private BlockchainConfigVO defaultOffConfig() {
        BlockchainConfigVO configVO = new BlockchainConfigVO();
        configVO.setSpuAudit(false);
        configVO.setOrderPay(false);
        configVO.setLogisticsDelivery(false);
        return configVO;
    }

    private ConfigSupplierQuery queryOf(Long supplierId) {
        ConfigSupplierQuery query = new ConfigSupplierQuery();
        query.setSupplierId(supplierId);
        return query;
    }
}
