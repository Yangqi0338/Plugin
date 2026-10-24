package com.newzkl.platform.plugin.blockchain.domain.impl;

import cn.hutool.core.util.StrUtil;
import cn.hutool.json.JSONUtil;
import com.newzkl.platform.base.common.core.model.exception.BaseErrorCode;
import com.newzkl.platform.base.common.core.model.exception.ThrowsException;
import com.newzkl.platform.plugin.blockchain.domain.SupplierBlockchainConfigDomain;
import com.newzkl.platform.plugin.blockchain.domain.adapt.api.BlockchainConfigApi;
import com.newzkl.platform.plugin.blockchain.domain.adapt.repository.ConfigSupplierRepository;
import com.newzkl.platform.plugin.blockchain.facade.model.BlockchainConfigVO;
import com.newzkl.platform.plugin.blockchain.facade.model.SupplierConfigItemVO;
import com.newzkl.platform.plugin.blockchain.facade.model.SupplierConfigVO;
import com.newzkl.platform.plugin.blockchain.infrastructure.entity.ConfigSupplierDO;
import com.newzkl.platform.plugin.blockchain.model.enums.EvidenceBizType;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import java.util.ArrayList;
import java.util.List;

/**
 * 供应商区块链配置领域服务实现
 *
 * <p>显隐与取值合并规则:
 * 平台关 → 该场景不出现在查询列表 (保存强制 false);
 * 平台开 → 供应商自身开关值, 未配置/解析失败按 false (签1 默认关)</p>
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class SupplierBlockchainConfigDomainImpl implements SupplierBlockchainConfigDomain {

    /**
     * 受配置管控的上链场景
     * @ext 与 BlockchainConfigVO.sceneOn 的 switch 保持同一场景集合
     */
    private static final List<EvidenceBizType> CONTROLLED_SCENES = List.of(
            EvidenceBizType.GOODS_AUDIT, EvidenceBizType.ORDER_PAY, EvidenceBizType.LOGISTICS_DELIVERY);

    private final BlockchainConfigApi blockchainConfigApi;
    private final ConfigSupplierRepository configSupplierRepository;

    @Override
    public List<SupplierConfigItemVO> querySupplierConfig(Long supplierId) {
        BlockchainConfigVO platformConfig = blockchainConfigApi.queryConfig();
        BlockchainConfigVO supplierConfig = parseSupplierConfig(supplierId);

        List<SupplierConfigItemVO> resultList = new ArrayList<>();
        for (EvidenceBizType scene : CONTROLLED_SCENES) {
            if (!platformConfig.sceneOn(scene)) {
                continue;
            }
            SupplierConfigItemVO itemVO = new SupplierConfigItemVO();
            itemVO.setKey(platformConfig.sceneField(scene));
            itemVO.setSwitchOn(supplierConfig.sceneOn(scene));
            itemVO.setChainPrice(platformConfig.getChainPrice());
            resultList.add(itemVO);
        }
        return resultList;
    }

    @Override
    public void saveSupplierConfig(Long supplierId, SupplierConfigVO configVO) {
        BlockchainConfigVO platformConfig = blockchainConfigApi.queryConfig();
        // 平台未开的场景供应商不能开, 平台关的场景强制落 false (平台后来关闭时存量 true 不再生效)
        configVO.setSpuAudit(normalizeSwitch(platformConfig.getSpuAudit(), configVO.getSpuAudit(), "商品审核"));
        configVO.setOrderPay(normalizeSwitch(platformConfig.getOrderPay(), configVO.getOrderPay(), "订单支付凭证"));
        configVO.setLogisticsDelivery(normalizeSwitch(platformConfig.getLogisticsDelivery(), configVO.getLogisticsDelivery(), "物流发货"));

        ConfigSupplierDO configSupplierDO = new ConfigSupplierDO();
        configSupplierDO.setSupplierId(supplierId);
        // 价格归平台管, 供应商行只存开关三字段
        SupplierConfigVO storageVO = new SupplierConfigVO();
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
