package com.newzkl.platform.plugin.blockchain.infrastructure.adapt.repository;

import com.newzkl.platform.plugin.blockchain.infrastructure.dao.ConfigSupplierDAO;
import com.newzkl.platform.plugin.blockchain.infrastructure.entity.ConfigSupplierDO;
import com.newzkl.platform.plugin.blockchain.facade.model.BlockchainConfigVO;
import com.newzkl.platform.base.common.ddd.model.enums.blockchain.BlockchainEnum.BizType;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.when;

/**
 * {@code ConfigSupplierRepositoryImpl} 行为测试
 *
 * <p>纯 JUnit 5 + Mockito, mock DAO 验证行内 JSON 解析回拷覆盖全部受控场景字段, 不连数据库</p>
 *
 * @author noah
 */
@ExtendWith(MockitoExtension.class)
@DisplayName("供应商配置仓储: JSON 解析回拷覆盖全部受控场景 + 缺行缺键按关兜底")
class ConfigSupplierRepositoryImplTest {

    @Mock
    private ConfigSupplierDAO configSupplierDAO;

    @InjectMocks
    private ConfigSupplierRepositoryImpl configSupplierRepository;

    /**
     * 构造一条供应商配置 DO
     */
    private ConfigSupplierDO doOf(String blockchainConfig) {
        ConfigSupplierDO configSupplierDO = new ConfigSupplierDO();
        configSupplierDO.setSupplierId(1L);
        configSupplierDO.setBlockchainConfig(blockchainConfig);
        return configSupplierDO;
    }

    @Test
    @DisplayName("全场景全开的存量 JSON 解析回拷后全场景全开")
    void querySupplierConfigParseAllScenes() {
        when(configSupplierDAO.getLw(any())).thenReturn(null);
        when(configSupplierDAO.selectOne(any())).thenReturn(doOf(
                "{\"spuAudit\":true,\"orderPay\":true,\"logisticsDelivery\":true,"
                        + "\"logisticsSigned\":true,\"orderReceive\":true,\"orderSettle\":true,"
                        + "\"certIssue\":true,\"goodsDistribution\":true,\"goodsModify\":true,"
                        + "\"channelSettle\":true}"));

        BlockchainConfigVO configVO = configSupplierRepository.querySupplierConfig(1L);

        for (BizType type : BizType.values()) {
            if (configVO.controlled(type)) {
                assertTrue(configVO.sceneOn(type), type + " 应为开");
            } else {
                // 数据集免费存证场景不受配置管控, 恒放行不扣费
                assertFalse(configVO.sceneOn(type), type + " 不受管控应为关");
            }
        }
    }

    @Test
    @DisplayName("存量 JSON 缺新场景键时缺键场景按关兜底")
    void querySupplierConfigMissingKeyFallbackOff() {
        when(configSupplierDAO.getLw(any())).thenReturn(null);
        when(configSupplierDAO.selectOne(any())).thenReturn(doOf(
                "{\"spuAudit\":true,\"orderPay\":true,\"logisticsDelivery\":true}"));

        BlockchainConfigVO configVO = configSupplierRepository.querySupplierConfig(1L);

        assertTrue(configVO.sceneOn(BizType.GOODS_AUDIT));
        assertFalse(configVO.sceneOn(BizType.LOGISTICS_SIGNED));
        assertFalse(configVO.sceneOn(BizType.ORDER_RECEIVE));
        assertFalse(configVO.sceneOn(BizType.ORDER_SETTLE));
        assertFalse(configVO.sceneOn(BizType.CERTIFICATE_ISSUE));
        assertFalse(configVO.sceneOn(BizType.GOODS_DISTRIBUTION));
        assertFalse(configVO.sceneOn(BizType.GOODS_MODIFY));
        assertFalse(configVO.sceneOn(BizType.CHANNEL_SETTLE));
    }
}
