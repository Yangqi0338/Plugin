package com.newzkl.platform.plugin.blockchain.domain.impl;

import cn.hutool.core.util.StrUtil;
import cn.hutool.json.JSONUtil;
import com.newzkl.platform.base.common.core.model.exception.BaseErrorCode;
import com.newzkl.platform.base.common.core.model.exception.ThrowsException;
import com.newzkl.platform.plugin.blockchain.domain.SupplierBlockchainConfigDomain;
import com.newzkl.platform.plugin.blockchain.domain.adapt.api.BlockchainConfigApi;
import com.newzkl.platform.plugin.blockchain.domain.adapt.repository.ConfigSupplierRepository;
import com.newzkl.platform.plugin.blockchain.facade.model.BlockchainConfigVO;
import com.newzkl.platform.plugin.blockchain.facade.model.SupplierBlockchainConfigVO;
import com.newzkl.platform.plugin.blockchain.infrastructure.entity.ConfigSupplierDO;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

/**
 * 供应商区块链配置领域服务实现
 *
 * <p>显隐与取值合并规则:
 * 平台关 → 字段 null (前端不显示, 保存强制 false);
 * 平台开 → 供应商自身开关值, 未配置/解析失败按 false (签1 默认关)</p>
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class SupplierBlockchainConfigDomainImpl implements SupplierBlockchainConfigDomain {

    private final BlockchainConfigApi blockchainConfigApi;
    private final ConfigSupplierRepository configSupplierRepository;

    @Override
    public SupplierBlockchainConfigVO querySupplierConfig(Long supplierId) {
        BlockchainConfigVO platformConfig = blockchainConfigApi.queryConfig();
        BlockchainConfigVO supplierConfig = parseSupplierConfig(supplierId);

        SupplierBlockchainConfigVO resultVO = new SupplierBlockchainConfigVO();
        resultVO.setSpuAudit(mergeSwitch(platformConfig.getSpuAudit(), supplierConfig.getSpuAudit()));
        resultVO.setOrderPay(mergeSwitch(platformConfig.getOrderPay(), supplierConfig.getOrderPay()));
        resultVO.setLogisticsDelivery(mergeSwitch(platformConfig.getLogisticsDelivery(), supplierConfig.getLogisticsDelivery()));
        resultVO.setChainPrice(platformConfig.getChainPrice());
        return resultVO;
    }

    @Override
    public void saveSupplierConfig(Long supplierId, SupplierBlockchainConfigVO configVO) {
        BlockchainConfigVO platformConfig = blockchainConfigApi.queryConfig();
        // 平台未开的场景供应商不能开, 平台关的场景强制落 false (平台后来关闭时存量 true 不再生效)
        configVO.setSpuAudit(normalizeSwitch(platformConfig.getSpuAudit(), configVO.getSpuAudit(), "商品审核"));
        configVO.setOrderPay(normalizeSwitch(platformConfig.getOrderPay(), configVO.getOrderPay(), "订单支付凭证"));
        configVO.setLogisticsDelivery(normalizeSwitch(platformConfig.getLogisticsDelivery(), configVO.getLogisticsDelivery(), "物流发货"));

        ConfigSupplierDO configSupplierDO = new ConfigSupplierDO();
        configSupplierDO.setSupplierId(supplierId);
        // 价格归平台管, 供应商行只存开关三字段
        SupplierBlockchainConfigVO storageVO = new SupplierBlockchainConfigVO();
        storageVO.setSpuAudit(configVO.getSpuAudit());
        storageVO.setOrderPay(configVO.getOrderPay());
        storageVO.setLogisticsDelivery(configVO.getLogisticsDelivery());
        configSupplierDO.setBlockchainConfig(JSONUtil.toJsonStr(storageVO));
        configSupplierRepository.save(configSupplierDO);
    }

    /**
     * 读取供应商自身开关 JSON
     *
     * @param supplierId 供应商账号ID
     * @return 开关配置; 未配置/解析失败返回全 false 的空对象, 永不返回 null
     */
    private BlockchainConfigVO parseSupplierConfig(Long supplierId) {
        BlockchainConfigVO supplierConfig = new BlockchainConfigVO();
        supplierConfig.setSpuAudit(false);
        supplierConfig.setOrderPay(false);
        supplierConfig.setLogisticsDelivery(false);
        ConfigSupplierDO configSupplierDO = configSupplierRepository.queryBySupplierId(supplierId);
        if (configSupplierDO == null || StrUtil.isBlank(configSupplierDO.getBlockchainConfig())) {
            return supplierConfig;
        }
        try {
            BlockchainConfigVO parsed = JSONUtil.toBean(configSupplierDO.getBlockchainConfig(), BlockchainConfigVO.class);
            if (parsed != null) {
                supplierConfig.setSpuAudit(Boolean.TRUE.equals(parsed.getSpuAudit()));
                supplierConfig.setOrderPay(Boolean.TRUE.equals(parsed.getOrderPay()));
                supplierConfig.setLogisticsDelivery(Boolean.TRUE.equals(parsed.getLogisticsDelivery()));
            }
        } catch (Exception e) {
            // 供应商行 JSON 损坏按默认关继续, 不把读入口打挂
            log.error("[blockchain][supplierConfig] 供应商区块链配置解析失败, 按全关兜底, supplierId : {}", supplierId, e);
        }
        return supplierConfig;
    }

    /**
     * 合并单个开关的显示值
     *
     * @param platformOn   平台开关
     * @param supplierOn   供应商开关 (未配置 false)
     * @return 平台关返回 null (前端不显示), 平台开返回供应商开关值
     */
    private Boolean mergeSwitch(Boolean platformOn, Boolean supplierOn) {
        if (!Boolean.TRUE.equals(platformOn)) {
            return null;
        }
        return Boolean.TRUE.equals(supplierOn);
    }

    /**
     * 保存路径归一单个开关
     *
     * @param platformOn 平台开关
     * @param supplierOn 供应商提交开关
     * @param sceneDesc  场景描述 (报错文案)
     * @return 归一后的开关值 (平台关恒 false)
     */
    private boolean normalizeSwitch(Boolean platformOn, Boolean supplierOn, String sceneDesc) {
        if (!Boolean.TRUE.equals(platformOn)) {
            if (Boolean.TRUE.equals(supplierOn)) {
                ThrowsException.exception(BaseErrorCode.PARAM, "平台未开启「" + sceneDesc + "」上链场景, 不能开启");
            }
            return false;
        }
        return Boolean.TRUE.equals(supplierOn);
    }
}
