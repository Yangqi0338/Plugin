package com.newzkl.platform.plugin.blockchain.domain.impl;

import com.newzkl.platform.base.common.core.model.exception.BaseErrorCode;
import com.newzkl.platform.base.common.core.model.exception.ThrowsException;
import com.newzkl.platform.plugin.blockchain.domain.SupplierBlockchainConfigDomain;
import com.newzkl.platform.plugin.blockchain.domain.adapt.api.BlockchainConfigApi;
import com.newzkl.platform.plugin.blockchain.domain.adapt.repository.ConfigSupplierRepository;
import com.newzkl.platform.plugin.blockchain.facade.model.BlockchainConfigVO;
import com.newzkl.platform.plugin.blockchain.facade.model.SupplierConfigItemVO;
import com.newzkl.platform.plugin.blockchain.facade.model.SupplierConfigVO;
import com.newzkl.platform.base.common.ddd.model.enums.blockchain.BlockchainEnum.BizType;
import lombok.RequiredArgsConstructor;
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
@Service
@RequiredArgsConstructor
public class SupplierBlockchainConfigDomainImpl implements SupplierBlockchainConfigDomain {

    /**
     * 受配置管控的上链场景
     * @ext 与 BlockchainConfigVO.sceneOn 的 switch 保持同一场景集合
     */
    private static final List<BizType> CONTROLLED_SCENES = List.of(
            BizType.GOODS_AUDIT, BizType.ORDER_PAY, BizType.LOGISTICS_DELIVERY);

    private final BlockchainConfigApi blockchainConfigApi;
    private final ConfigSupplierRepository configSupplierRepository;

    @Override
    public List<SupplierConfigItemVO> querySupplierConfig(Long supplierId) {
        BlockchainConfigVO platformConfig = blockchainConfigApi.queryConfig();
        BlockchainConfigVO supplierConfig = configSupplierRepository.querySupplierConfig(supplierId);

        List<SupplierConfigItemVO> resultList = new ArrayList<>();
        for (BizType scene : CONTROLLED_SCENES) {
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

        // 价格归平台管, 供应商行只存开关三字段
        BlockchainConfigVO storageVO = new BlockchainConfigVO();
        storageVO.setSpuAudit(configVO.getSpuAudit());
        storageVO.setOrderPay(configVO.getOrderPay());
        storageVO.setLogisticsDelivery(configVO.getLogisticsDelivery());
        configSupplierRepository.save(supplierId, storageVO);
    }

    /**
     * 保存路径归一单个开关 (平台关恒 false, 平台未开场景传 true 报参数异常)
     */
    private boolean normalizeSwitch(Boolean platformOn, Boolean supplierOn, String sceneDesc) {
        if (!Boolean.TRUE.equals(platformOn)) {
            ThrowsException.isTrue(Boolean.TRUE.equals(supplierOn), BaseErrorCode.PARAM, "平台未开启「" + sceneDesc + "」上链场景, 不能开启");
            return false;
        }
        return Boolean.TRUE.equals(supplierOn);
    }
}
