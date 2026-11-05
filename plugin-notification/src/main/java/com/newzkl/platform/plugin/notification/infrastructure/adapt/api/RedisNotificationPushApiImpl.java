package com.newzkl.platform.plugin.notification.infrastructure.adapt.api;

import com.newzkl.platform.plugin.notification.domain.adapt.api.NotificationPushApi;
import com.newzkl.platform.plugin.notification.model.constant.NotificationConstant;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.redisson.api.RedissonClient;
import org.springframework.stereotype.Component;

/**
 * {@link NotificationPushApi} 出站实现, 经 Redisson 主题跨实例广播通知ID
 *
 * @author KC
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class RedisNotificationPushApiImpl implements NotificationPushApi {

    private final RedissonClient redissonClient;

    @Override
    public void published(Long notificationId) {
        try {
            redissonClient.getTopic(NotificationConstant.PUBLISHED_TOPIC).publish(notificationId);
        } catch (RuntimeException e) {
            // 推送尽力而为: 数据已提交, 广播失败只影响实时性, 客户端刷新未读数兜底
            log.warn("站内信发布广播失败, notificationId={}", notificationId, e);
        }
    }
}
