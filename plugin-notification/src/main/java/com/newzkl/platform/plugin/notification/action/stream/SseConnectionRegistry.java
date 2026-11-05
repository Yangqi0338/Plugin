package com.newzkl.platform.plugin.notification.action.stream;

import com.newzkl.platform.plugin.notification.domain.service.NotificationVisibility;
import com.newzkl.platform.plugin.notification.model.constant.NotificationConstant;
import com.newzkl.platform.plugin.notification.model.dto.Notification;
import com.newzkl.platform.plugin.notification.model.dto.NotificationTarget;
import com.newzkl.platform.plugin.notification.model.vo.NotificationReceiverVO;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Component;
import org.springframework.web.servlet.mvc.method.annotation.SseEmitter;

import java.io.IOException;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.function.Supplier;

/**
 * 本实例 SSE 连接表
 *
 * <p>按 accountId:identity 分组保存在线连接, 单接收方至多 {@link NotificationConstant#SSE_MAX_CONNECTIONS_PER_RECEIVER} 条,
 * 超出时关闭最早的; 连接完成、超时、出错或发送失败即移出。推送按 {@link NotificationVisibility} 判定可见性</p>
 *
 * @author KC
 */
@Slf4j
@Component
public class SseConnectionRegistry {

    private final Map<String, List<Connection>> connections = new ConcurrentHashMap<>();

    private final Supplier<SseEmitter> emitterFactory;

    /**
     * 按默认超时创建连接的连接表
     */
    public SseConnectionRegistry() {
        this(() -> new SseEmitter(NotificationConstant.SSE_TIMEOUT_MILLIS));
    }

    /**
     * 指定连接工厂的连接表
     *
     * @param emitterFactory SSE 连接工厂
     */
    SseConnectionRegistry(Supplier<SseEmitter> emitterFactory) {
        this.emitterFactory = emitterFactory;
    }

    /**
     * 为接收方登记新连接
     *
     * @param receiver 接收方
     * @return SSE 连接
     */
    public SseEmitter register(NotificationReceiverVO receiver) {
        SseEmitter emitter = emitterFactory.get();
        Connection connection = new Connection(receiver, emitter);
        String key = keyOf(receiver);
        emitter.onCompletion(() -> remove(key, connection));
        emitter.onTimeout(() -> remove(key, connection));
        emitter.onError(e -> remove(key, connection));

        List<Connection> evicted = new ArrayList<>();
        connections.compute(key, (k, list) -> {
            List<Connection> current = list == null ? new CopyOnWriteArrayList<>() : list;
            current.add(connection);
            while (current.size() > NotificationConstant.SSE_MAX_CONNECTIONS_PER_RECEIVER) {
                evicted.add(current.removeFirst());
            }
            return current;
        });
        evicted.forEach(c -> c.emitter().complete());
        return emitter;
    }

    /**
     * 向可见的在线连接推送通知
     *
     * @param notification 通知
     * @param targets      指定接收方列表
     */
    public void broadcast(Notification notification, List<NotificationTarget> targets) {
        Map<String, Object> payload = new LinkedHashMap<>();
        payload.put("type", "notice");
        payload.put("id", notification.getId());
        payload.put("category", notification.getCategory());
        payload.put("title", notification.getTitle());
        connections.forEach((key, list) -> list.forEach(connection -> {
            if (NotificationVisibility.visible(notification, targets, connection.receiver())) {
                send(key, connection, SseEmitter.event().name("notice").data(payload, MediaType.APPLICATION_JSON));
            }
        }));
    }

    /**
     * 向全部连接发送心跳
     *
     * <p>注释帧, 客户端不触发事件, 仅防代理因空闲断流</p>
     */
    public void heartbeat() {
        connections.forEach((key, list) -> list.forEach(connection ->
                send(key, connection, SseEmitter.event().comment("ping"))));
    }

    /**
     * 当前连接总数
     *
     * @return 连接数
     */
    public int size() {
        return connections.values().stream().mapToInt(List::size).sum();
    }

    private void send(String key, Connection connection, SseEmitter.SseEventBuilder event) {
        try {
            connection.emitter().send(event);
        } catch (IOException | IllegalStateException e) {
            log.debug("SSE 连接发送失败, 移出连接表, key={}", key);
            remove(key, connection);
            connection.emitter().completeWithError(e);
        }
    }

    private void remove(String key, Connection connection) {
        connections.computeIfPresent(key, (k, list) -> {
            list.remove(connection);
            return list.isEmpty() ? null : list;
        });
    }

    private static String keyOf(NotificationReceiverVO receiver) {
        return receiver.accountId() + ":" + receiver.identity().getCode();
    }

    /**
     * 在线连接
     *
     * @param receiver 接收方
     * @param emitter  SSE 连接
     */
    record Connection(NotificationReceiverVO receiver, SseEmitter emitter) {
    }
}
