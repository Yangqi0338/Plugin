package com.newzkl.platform.plugin.notification.domain.adapt.repository;

import com.newzkl.platform.plugin.notification.model.vo.NotificationReceiverVO;

import java.time.LocalDateTime;
import java.util.List;

/**
 * 站内信已读回执仓储
 *
 * @author KC
 */
public interface NotificationReadRepository {

    /**
     * 记录单条已读
     *
     * <p>已存在回执时保持首读时间不变</p>
     *
     * @param notificationId 通知ID
     * @param receiver       接收方
     * @param readTime       已读时间
     * @return true 表示新写入, false 表示此前已读
     */
    boolean markRead(Long notificationId, NotificationReceiverVO receiver, LocalDateTime readTime);

    /**
     * 批量记录已读
     *
     * @param notificationIds 通知ID列表
     * @param receiver        接收方
     * @param readTime        已读时间
     */
    void markReadBatch(List<Long> notificationIds, NotificationReceiverVO receiver, LocalDateTime readTime);
}
