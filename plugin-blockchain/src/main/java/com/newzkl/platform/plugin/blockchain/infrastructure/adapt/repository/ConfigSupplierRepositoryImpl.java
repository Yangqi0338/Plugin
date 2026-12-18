package com.newzkl.platform.plugin.blockchain.infrastructure.adapt.repository;

import cn.hutool.core.util.StrUtil;
import cn.hutool.json.JSONUtil;
import com.newzkl.platform.base.common.ddd.model.enums.blockchain.BlockchainEnum.BizType;
import com.newzkl.platform.base.common.core.mybatis.support.RepositorySupport;
import com.newzkl.platform.plugin.blockchain.domain.adapt.repository.ConfigSupplierRepository;
import com.newzkl.platform.plugin.blockchain.facade.model.BlockchainConfigVO;
import com.newzkl.platform.plugin.blockchain.infrastructure.dao.ConfigSupplierDAO;
import com.newzkl.platform.plugin.blockchain.infrastructure.entity.ConfigSupplierDO;
import com.newzkl.platform.plugin.blockchain.model.dto.ConfigSupplierDTO;
import com.newzkl.platform.plugin.blockchain.model.query.ConfigSupplierQuery;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Repository;

/**
 * {@code ConfigSupplierRepository} 的仓储实现
 *
 * <p>每方法单次持久化 IO, 存在性判断与 insert/update 编排上移领域层
 * (照 OrderRepositoryImpl 拆单 IO 先例); 行内 JSON 解析在本实现收敛, 调用方免重复解析</p>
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
                // 场景清单以 BlockchainConfigVO.sceneField 穷举为单一权威, 新增场景无需改本方法
                for (BizType type : BizType.values()) {
                    configVO.setSwitch(type, Boolean.TRUE.equals(parsed.switchOf(type)));
                }
            }
        } catch (Exception e) {
            // 供应商行 JSON 损坏按默认关继续, 不把读入口打挂
            log.error("供应商区块链配置解析失败, 按全关兜底, supplierId : {}", supplierId, e);
        }
        return configVO;
    }

    @Override
    public ConfigSupplierDTO find(Long supplierId) {
        ConfigSupplierDO configSupplierDO = configSupplierDAO.selectOne(configSupplierDAO.getLw(queryOf(supplierId)));
        if (configSupplierDO == null) {
            return null;
        }
        return ConfigSupplierDTO.builder()
                .supplierId(configSupplierDO.getSupplierId())
                .blockchainConfig(configSupplierDO.getBlockchainConfig())
                .build();
    }

    @Override
    public void insert(ConfigSupplierDTO dto) {
        configSupplierDAO.insert(doOf(dto));
    }

    @Override
    public void update(ConfigSupplierDTO dto) {
        configSupplierDAO.update(doOf(dto), configSupplierDAO.getLw(queryOf(dto.getSupplierId())));
    }

    private ConfigSupplierDO doOf(ConfigSupplierDTO dto) {
        ConfigSupplierDO configSupplierDO = new ConfigSupplierDO();
        configSupplierDO.setSupplierId(dto.getSupplierId());
        configSupplierDO.setBlockchainConfig(dto.getBlockchainConfig());
        return configSupplierDO;
    }

    private BlockchainConfigVO defaultOffConfig() {
        BlockchainConfigVO configVO = new BlockchainConfigVO();
        configVO.defaultNullSwitches();
        return configVO;
    }

    private ConfigSupplierQuery queryOf(Long supplierId) {
        ConfigSupplierQuery query = new ConfigSupplierQuery();
        query.setSupplierId(supplierId);
        return query;
    }
}
