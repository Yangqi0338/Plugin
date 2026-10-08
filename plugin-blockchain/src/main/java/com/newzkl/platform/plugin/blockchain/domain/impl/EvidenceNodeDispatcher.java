package com.newzkl.platform.plugin.blockchain.domain.impl;

import cn.hutool.core.util.StrUtil;
import cn.hutool.json.JSONObject;
import cn.hutool.json.JSONUtil;
import com.newzkl.platform.plugin.blockchain.domain.adapt.handler.EvidenceNodeHandler;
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
 * 并统一完成负载 JSON 解析, handler 只管业务组装; 发送侧经 {@code BlockchainMQProducer},
 * 任务侧上链成功后经 {@code EvidenceDomainImpl#dispatchOnSuccess} 回调节点后置</p>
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
     * 构造分发器并建路由表
     *
     * @param handlers 容器内全部节点 handler
     * @throws IllegalStateException 存在重复事件键时抛出 (fail-fast)
     */
    public EvidenceNodeDispatcher(List<EvidenceNodeHandler> handlers) {
        handlerMap = new HashMap<>();
        for (EvidenceNodeHandler handler : handlers) {
            EvidenceNodeHandler previous = handlerMap.putIfAbsent(handler.event(), handler);
            if (previous != null) {
                throw new IllegalStateException("重复的上链节点路由键 : " + handler.event()
                        + ", " + previous.getClass().getName() + " 与 " + handler.getClass().getName());
            }
        }
    }

    /**
     * 按事件键分发组装待上链记录
     *
     * <p>事件键未路由 / 负载非 JSON / 解析失败 / handler 不命中均返回 empty, 不产生脏记录</p>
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
        return handler.build(payload);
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
