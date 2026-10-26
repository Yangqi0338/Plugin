package com.newzkl.platform.plugin.blockchain.domain.impl;

import cn.hutool.core.util.StrUtil;
import cn.hutool.json.JSONObject;
import cn.hutool.json.JSONUtil;
import com.newzkl.platform.plugin.blockchain.domain.adapt.api.BlockchainConfigApi;
import com.newzkl.platform.plugin.blockchain.domain.adapt.handler.EvidenceNodeHandler;
import com.newzkl.platform.plugin.blockchain.domain.adapt.repository.ConfigSupplierRepository;
import com.newzkl.platform.plugin.blockchain.facade.model.BlockchainConfigVO;
import com.newzkl.platform.plugin.blockchain.infrastructure.entity.ConfigSupplierDO;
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
 * <p>收集 Spring 容器全部 {@link EvidenceNodeHandler} 按事件键建路由表(重复事件键启动即抛错),
 * 并统一完成负载 JSON 解析与上链判定, handler 只管业务组装; 发送侧经 {@code BlockchainMQProducer},
 * 任务侧上链成功后经 {@code EvidenceDomainImpl#dispatchOnSuccess} 回调节点后置</p>
 *
 * <p>上链判定在写入存证记录时进行: 平台开关与供应商个性化开关同时开启才落记录;
 * 供应商按记录 accountId 定位配置, 账户三件套由 handler 组装时回填</p>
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
            EvidenceNodeHandler previous = handlerMap.putIfAbsent(handler.event(), handler);
            if (previous != null) {
                throw new IllegalStateException("重复的上链节点路由键 : " + handler.event()
                        + ", " + previous.getClass().getName() + " 与 " + handler.getClass().getName());
            }
        }
        this.blockchainConfigApi = blockchainConfigApi;
        this.configSupplierRepository = configSupplierRepository;
    }

    /**
     * 按事件键分发组装待上链记录, 写入前按配置判定是否上链
     *
     * <p>事件键未路由 / 负载非 JSON / 解析失败 / handler 不命中均返回 empty, 不产生脏记录;
     * 受配置管控场景判定未通过的也返回 empty, 不产生存证记录</p>
     *
     * @param event   来源事件键 (MQ tag)
     * @param message 消息负载原文
     * @return 待上链记录 (不命中返回 empty)
     */
    public Optional<BlockEvidenceDTO> build(String event, String message) {
        EvidenceNodeHandler handler = handlerMap.get(event);
        if (handler == null) {
            return Optional.empty();
        }
        JSONObject payload = parsePayload(message);
        if (payload == null) {
            return Optional.empty();
        }
        return handler.build(payload).filter(this::chainAllowed);
    }

    /**
     * 按事件键路由 handler
     *
     * @param event 来源事件键 (MQ tag)
     * @return 节点 handler (未注册返回 empty)
     */
    public Optional<EvidenceNodeHandler> route(String event) {
        return Optional.ofNullable(handlerMap.get(event));
    }

    /**
     * 上链判定: 平台开关与账户个性化开关同时开启才落存证记录
     *
     * <p>未收录场景(注册/退货/结算/证书)不受配置管控恒放行;
     * 平台关直接不落记录; 平台开再按账户匹配个性化配置</p>
     *
     * @param record handler 组装出的待上链记录
     * @return true=允许落存证记录
     */
    private boolean chainAllowed(BlockEvidenceDTO record) {
        BlockchainConfigVO platformConfig = blockchainConfigApi.queryConfig();
        if (!platformConfig.controlled(record.getBizType())) {
            return true;
        }
        if (!platformConfig.sceneOn(record.getBizType())) {
            return false;
        }
        boolean allowed = personalSceneOn(record);
        if (!allowed) {
            log.info("上链判定未通过, 不产生存证记录, bizType : {}, bizNo : {}, accountId : {}",
                    record.getBizType(), record.getBizNo(), record.getAccountId());
        }
        return allowed;
    }

    /**
     * 读取供应商个性化配置并匹配该场景开关
     *
     * <p>按记录 accountId 定位 config_supplier 行, 取该场景供应商开关;
     * 未配置/JSON 损坏按默认关 (供应商配置签1 口径), 判定永不抛错</p>
     *
     * @param record 待上链记录 (取 accountId/bizType)
     * @return 供应商该场景开关
     */
    private boolean personalSceneOn(BlockEvidenceDTO record) {
        ConfigSupplierDO configSupplierDO = configSupplierRepository.queryBySupplierId(record.getAccountId());
        if (configSupplierDO == null || StrUtil.isBlank(configSupplierDO.getBlockchainConfig())) {
            return false;
        }
        try {
            BlockchainConfigVO parsed = JSONUtil.toBean(configSupplierDO.getBlockchainConfig(), BlockchainConfigVO.class);
            return parsed != null && parsed.sceneOn(record.getBizType());
        } catch (Exception e) {
            log.error("供应商区块链配置解析失败, 按关兜底, accountId : {}", record.getAccountId(), e);
            return false;
        }
    }

    /**
     * 解析消息负载为 JSON 对象
     *
     * @param message 消息负载
     * @return JSON 对象 (空/非 JSON/解析失败返回 null)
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
