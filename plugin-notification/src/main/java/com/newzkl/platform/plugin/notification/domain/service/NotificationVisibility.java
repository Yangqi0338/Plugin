package com.newzkl.platform.plugin.notification.domain.service;

import com.newzkl.platform.plugin.notification.model.dto.Notification;
import com.newzkl.platform.plugin.notification.model.dto.NotificationTarget;
import com.newzkl.platform.plugin.notification.model.enums.NotificationEnum;
import com.newzkl.platform.plugin.notification.model.vo.NotificationReceiverVO;

import java.util.List;
import java.util.Objects;

/**
 * 站内信可见性判定
 *
 * <p>内存版规则, 供 SSE 推送判定在线连接; 须与 {@code NotificationDAO.xml} 的 visibleCondition 保持一致:
 * 已发布且满足其一, 全站; 筛选范围命中身份或客户端(并集); 指定账号命中 accountId + identity</p>
 *
 * @author KC
 */
public final class NotificationVisibility {

    private NotificationVisibility() {
    }

    /**
     * 判定通知对接收方是否可见
     *
     * @param notification 通知
     * @param targets      指定接收方列表, 非 ACCOUNT 范围可为空
     * @param receiver     接收方
     * @return true 表示可见
     */
    public static boolean visible(Notification notification, List<NotificationTarget> targets, NotificationReceiverVO receiver) {
        if (notification == null || receiver == null || notification.getStatus() != NotificationEnum.Status.PUBLISHED) {
            return false;
        }
        return switch (notification.getScope()) {
            case ALL -> true;
            case FILTER -> contains(notification.getTargetIdentities(), receiver.identity())
                    || contains(notification.getTargetClients(), receiver.client());
            case ACCOUNT -> targets != null && targets.stream().anyMatch(t ->
                    Objects.equals(t.getAccountId(), receiver.accountId()) && t.getIdentity() == receiver.identity());
        };
    }

    private static <T> boolean contains(List<T> list, T value) {
        return value != null && list != null && list.contains(value);
    }
}
