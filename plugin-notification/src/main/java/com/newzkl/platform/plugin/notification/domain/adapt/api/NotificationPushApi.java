package com.newzkl.platform.plugin.notification.domain.adapt.api;

/**
 * 站内信推送出站端口
 *
 * <p>只广播通知ID, 各实例自行加载通知并判定本地在线连接的可见性; 推送尽力而为, 不影响数据结果</p>
 *
 * @author KC
 */
public interface NotificationPushApi {

    /**
     * 广播通知已发布
     *
     * @param notificationId 通知ID
     */
    void published(Long notificationId);
}
