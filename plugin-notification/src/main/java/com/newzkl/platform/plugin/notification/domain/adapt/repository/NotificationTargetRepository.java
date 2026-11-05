package com.newzkl.platform.plugin.notification.domain.adapt.repository;

import com.newzkl.platform.plugin.notification.model.dto.NotificationTarget;

import java.util.List;

/**
 * 站内信指定接收方仓储
 *
 * @author KC
 */
public interface NotificationTargetRepository {

    /**
     * 批量新增指定接收方
     *
     * @param targets 指定接收方列表
     */
    void saveBatch(List<NotificationTarget> targets);

    /**
     * 删除通知的全部指定接收方
     *
     * @param notificationId 通知ID
     * @return 影响行数
     */
    int deleteByNotificationId(Long notificationId);

    /**
     * 列出通知的指定接收方
     *
     * @param notificationId 通知ID
     * @return 指定接收方列表
     */
    List<NotificationTarget> list(Long notificationId);

    /**
     * 统计通知的指定接收方数量
     *
     * @param notificationId 通知ID
     * @return 数量
     */
    long count(Long notificationId);
}
