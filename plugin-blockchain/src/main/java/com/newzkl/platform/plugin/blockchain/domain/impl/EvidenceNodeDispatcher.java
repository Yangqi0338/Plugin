package com.newzkl.platform.plugin.blockchain.domain.impl;

import cn.hutool.core.util.StrUtil;
import cn.hutool.json.JSONObject;
import cn.hutool.json.JSONUtil;
import com.newzkl.platform.base.common.ddd.model.enums.finance.PurseEnum;
import com.newzkl.platform.plugin.blockchain.domain.adapt.api.BlockchainConfigApi;
import com.newzkl.platform.plugin.blockchain.domain.adapt.handler.EvidenceNodeHandler;
import com.newzkl.platform.plugin.blockchain.domain.adapt.repository.ConfigSupplierRepository;
import com.newzkl.platform.plugin.blockchain.facade.model.BlockchainConfigVO;
import com.newzkl.platform.plugin.blockchain.model.dto.BlockEvidenceDTO;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;

/**
 * 上链节点分发器
 *
 * @author noah
 */
@Slf4j
@Component
public class EvidenceNodeDispatcher {

    /**
     * 事件键 → handler 路由表
     */
    private final Map<String, EvidenceNodeHandler> handlerMap;

    /**
     * 区块链配置出站端口 (平台配置)
     */
    private final BlockchainConfigApi blockchainConfigApi;

    /**
     * 供应商个性化配置仓储端口
     */
    private final ConfigSupplierRepository configSupplierRepository;

    /**
     * 构造分发器并建路由表
     *
     * @param handlers                 容器内全部节点 handler
     * @param blockchainConfigApi      区块链配置出站端口
     * @param configSupplierRepository 供应商个性化配置仓储端口
     * @throws IllegalStateException 存在重复事件键时抛出 (fail-fast)
     */
    public EvidenceNodeDispatcher(List<EvidenceNodeHandler> handlers,
                                  BlockchainConfigApi blockchainConfigApi,
                                  ConfigSupplierRepository configSupplierRepository) {
        handlerMap = new HashMap<>();
        for (EvidenceNodeHandler handler : handlers) {
            EvidenceNodeHandler previous = handlerMap.putIfAbsent(handler.bizType().getEvent(), handler);
            if (previous != null) {
                throw new IllegalStateException("重复的上链节点路由键 : " + handler.bizType().getEvent()
                        + ", " + previous.getClass().getName() + " 与 " + handler.getClass().getName());
            }
        }
        this.blockchainConfigApi = blockchainConfigApi;
        this.configSupplierRepository = configSupplierRepository;
    }

    /**
     * 按事件键分发组装待上链记录, 写入前按配置判定是否上链 (不命中/非 JSON/判定未过均返回空列表)
     */
    public List<BlockEvidenceDTO> build(String event, String message) {
        EvidenceNodeHandler handler = handlerMap.get(event);
        if (handler == null) {
            return List.of();
        }
        JSONObject payload = parsePayload(message);
        if (payload == null) {
            return List.of();
        }
        List<BlockEvidenceDTO> records = handler.build(payload);
        if (records.isEmpty()) {
            return records;
        }
        return chainAllowed(records) ? records : List.of();
    }

    public Optional<EvidenceNodeHandler> route(String event) {
        return Optional.ofNullable(handlerMap.get(event));
    }

    /**
     * 上链判定 (整单同判): 平台开关与供应商个性化开关同时开启才落存证记录
     */
    private boolean chainAllowed(List<BlockEvidenceDTO> records) {
        BlockEvidenceDTO first = records.get(0);
        BlockchainConfigVO platformConfig = blockchainConfigApi.queryConfig();
        if (!platformConfig.controlled(first.getBizType())) {
            return true;
        }
        if (!platformConfig.sceneOn(first.getBizType())) {
            return false;
        }
        Long supplierId = records.stream()
                .filter(r -> PurseEnum.User.SUPPLIER.getCode().equals(r.getAccountType()))
                .map(BlockEvidenceDTO::getAccountId)
                .findFirst()
                .orElse(null);
        if (supplierId == null) {
            // 记录未携带供应商身份 (脏数据/口径变化), 查供应商配置会退化为无条件查询, 按仅平台开关判定放行
            log.warn("存证记录未携带供应商身份, 按仅平台开关判定上链, bizType : {}, bizNo : {}",
                    first.getBizType(), first.getBizNo());
            return true;
        }
        boolean allowed = configSupplierRepository.querySupplierConfig(supplierId).sceneOn(first.getBizType());
        if (!allowed) {
            log.info("上链判定未通过, 不产生存证记录, bizType : {}, bizNo : {}, supplierId : {}",
                    first.getBizType(), first.getBizNo(), supplierId);
        }
        return allowed;
    }

    /**
     * 解析消息负载为 JSON 对象 (空/非 JSON/解析失败返回 null)
     */
    private JSONObject parsePayload(String message) {
        if (StrUtil.isEmpty(message) || !JSONUtil.isTypeJSON(message)) {
            return null;
        }
        try {
            return JSONUtil.parseObj(message);
        } catch (Exception e) {
            log.warn("消息负载 JSON 解析失败, 放行不存证, message : {}", message, e);
            return null;
        }
    }
}
