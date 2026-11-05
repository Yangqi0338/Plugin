package com.newzkl.platform.plugin.notification.action.stream;

import com.newzkl.platform.plugin.notification.domain.service.NotificationDomain;
import com.newzkl.platform.plugin.notification.model.constant.NotificationConstant;
import com.newzkl.platform.plugin.notification.model.dto.Notification;
import com.newzkl.platform.plugin.notification.model.dto.NotificationTarget;
import com.newzkl.platform.plugin.notification.model.enums.NotificationEnum;
import jakarta.annotation.PostConstruct;
import jakarta.annotation.PreDestroy;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.redisson.api.RTopic;
import org.redisson.api.RedissonClient;
import org.springframework.stereotype.Component;

import java.util.Collections;
import java.util.List;
import java.util.concurrent.Executors;
import java.util.concurrent.ScheduledExecutorService;
import java.util.concurrent.TimeUnit;

/**
 * 通知发布广播监听
 *
 * <p>每个实例订阅 {@link NotificationConstant#PUBLISHED_TOPIC}, 收到通知ID后加载通知与指定接收方,
 * 交本实例 {@link SseConnectionRegistry} 推送; 同时调度 SSE 心跳</p>
 *
 * @author KC
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class NotificationTopicListener {

    private final RedissonClient redissonClient;
    private final NotificationDomain notificationDomain;
    private final SseConnectionRegistry sseConnectionRegistry;

    private ScheduledExecutorService heartbeatExecutor;
    private int listenerId;

    /**
     * 订阅发布主题并启动心跳
     */
    @PostConstruct
    public void start() {
        RTopic topic = redissonClient.getTopic(NotificationConstant.PUBLISHED_TOPIC);
        listenerId = topic.addListener(Long.class, (channel, notificationId) -> dispatch(notificationId));
        heartbeatExecutor = Executors.newSingleThreadScheduledExecutor(Thread.ofVirtual().name("notification-sse-heartbeat").factory());
        heartbeatExecutor.scheduleAtFixedRate(this::heartbeat, NotificationConstant.SSE_HEARTBEAT_SECONDS,
                NotificationConstant.SSE_HEARTBEAT_SECONDS, TimeUnit.SECONDS);
    }

    /**
     * 退订主题并停止心跳
     */
    @PreDestroy
    public void stop() {
        redissonClient.getTopic(NotificationConstant.PUBLISHED_TOPIC).removeListener(listenerId);
        if (heartbeatExecutor != null) {
            heartbeatExecutor.shutdownNow();
        }
    }

    /**
     * 加载通知并推送给本实例的可见连接
     *
     * @param notificationId 通知ID
     */
    void dispatch(Long notificationId) {
        if (sseConnectionRegistry.size() == 0) {
            return;
        }
        try {
            Notification notification = notificationDomain.get(notificationId);
            if (notification == null || notification.getStatus() != NotificationEnum.Status.PUBLISHED) {
                return;
            }
            List<NotificationTarget> targets = notification.getScope() == NotificationEnum.Scope.ACCOUNT
                    ? notificationDomain.targets(notificationId) : Collections.emptyList();
            sseConnectionRegistry.broadcast(notification, targets);
        } catch (RuntimeException e) {
            log.warn("站内信推送失败, notificationId={}", notificationId, e);
        }
    }

    private void heartbeat() {
        try {
            sseConnectionRegistry.heartbeat();
        } catch (RuntimeException e) {
            log.warn("站内信 SSE 心跳异常", e);
        }
    }
}
