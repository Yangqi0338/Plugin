package com.newzkl.platform.plugin.blockchain.domain.impl;

import cn.hutool.json.JSONUtil;
import com.newzkl.platform.base.common.core.model.exception.BaseErrorCode;
import com.newzkl.platform.base.common.core.model.exception.ThrowsException;
import com.newzkl.platform.plugin.blockchain.domain.SupplierBlockchainConfigDomain;
import com.newzkl.platform.plugin.blockchain.domain.adapt.api.BlockchainConfigApi;
import com.newzkl.platform.plugin.blockchain.domain.adapt.repository.ConfigSupplierRepository;
import com.newzkl.platform.plugin.blockchain.facade.model.BlockchainConfigVO;
import com.newzkl.platform.plugin.blockchain.facade.model.SupplierConfigItemVO;
import com.newzkl.platform.plugin.blockchain.facade.model.SupplierConfigVO;
import com.newzkl.platform.plugin.blockchain.model.dto.ConfigSupplierDTO;
import com.newzkl.platform.base.common.ddd.model.enums.blockchain.BlockchainEnum.BizType;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.dao.DuplicateKeyException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.ArrayList;
import java.util.List;

/**
 * 供应商区块链配置领域服务实现
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class SupplierBlockchainConfigDomainImpl implements SupplierBlockchainConfigDomain {

    private final BlockchainConfigApi blockchainConfigApi;
    private final ConfigSupplierRepository configSupplierRepository;

    @Override
    public List<SupplierConfigItemVO> querySupplierConfig(Long supplierId) {
        BlockchainConfigVO platformConfig = blockchainConfigApi.queryConfig();
        BlockchainConfigVO supplierConfig = configSupplierRepository.querySupplierConfig(supplierId);

        // 受控场景集合以 BlockchainConfigVO.sceneField 穷举为单一权威, 此处遍历全量枚举 + controlled 过滤
        List<SupplierConfigItemVO> resultList = new ArrayList<>();
        for (BizType scene : BizType.values()) {
            if (!platformConfig.controlled(scene) || !platformConfig.sceneOn(scene)) {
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
    @Transactional(rollbackFor = Exception.class)
    public void saveSupplierConfig(Long supplierId, SupplierConfigVO configVO) {
        BlockchainConfigVO platformConfig = blockchainConfigApi.queryConfig();
        // 平台未开的场景供应商不能开, 平台关的场景强制落 false (平台后来关闭时存量 true 不再生效)
        configVO.setSpuAudit(normalizeSwitch(platformConfig.getSpuAudit(), configVO.getSpuAudit(), "商品审核"));
        configVO.setOrderPay(normalizeSwitch(platformConfig.getOrderPay(), configVO.getOrderPay(), "订单支付凭证"));
        configVO.setLogisticsDelivery(normalizeSwitch(platformConfig.getLogisticsDelivery(), configVO.getLogisticsDelivery(), "物流发货"));
        configVO.setLogisticsSigned(normalizeSwitch(platformConfig.getLogisticsSigned(), configVO.getLogisticsSigned(), "物流签收"));
        configVO.setOrderReceive(normalizeSwitch(platformConfig.getOrderReceive(), configVO.getOrderReceive(), "订单确认收货"));
        configVO.setOrderSettle(normalizeSwitch(platformConfig.getOrderSettle(), configVO.getOrderSettle(), "结算打款完成"));

        // 价格归平台管, 供应商行只存开关六字段
        BlockchainConfigVO storageVO = new BlockchainConfigVO();
        storageVO.setSpuAudit(configVO.getSpuAudit());
        storageVO.setOrderPay(configVO.getOrderPay());
        storageVO.setLogisticsDelivery(configVO.getLogisticsDelivery());
        storageVO.setLogisticsSigned(configVO.getLogisticsSigned());
        storageVO.setOrderReceive(configVO.getOrderReceive());
        storageVO.setOrderSettle(configVO.getOrderSettle());
        ConfigSupplierDTO dto = ConfigSupplierDTO.builder()
                .supplierId(supplierId)
                .blockchainConfig(JSONUtil.toJsonStr(storageVO))
                .build();

        // 行存在性判断与写入编排上移领域层 (仓储每方法单 IO); 并发首插撞唯一索引幂等转 update
        if (configSupplierRepository.find(supplierId) == null) {
            try {
                configSupplierRepository.insert(dto);
            } catch (DuplicateKeyException e) {
                log.info("供应商区块链配置并发首插撞唯一索引, 幂等转更新, supplierId : {}", supplierId);
                configSupplierRepository.update(dto);
            }
        } else {
            configSupplierRepository.update(dto);
        }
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
