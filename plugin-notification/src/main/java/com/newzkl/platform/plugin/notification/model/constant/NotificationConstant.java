package com.newzkl.platform.plugin.notification.model.constant;

/**
 * 站内信常量
 *
 * @author KC
 */
public final class NotificationConstant {

    private NotificationConstant() {
    }

    /**
     * 通知发布广播主题
     * @ext Redisson RTopic 名, 消息体为通知ID
     */
    public static final String PUBLISHED_TOPIC = "notification:published";

    /**
     * SSE 连接超时毫秒数
     * @ext 30 分钟, 超时后客户端自行重连
     */
    public static final long SSE_TIMEOUT_MILLIS = 30 * 60 * 1000L;

    /**
     * SSE 心跳间隔秒数
     */
    public static final long SSE_HEARTBEAT_SECONDS = 25L;

    /**
     * 单接收方最大 SSE 连接数
     * @ext 超出时关闭最早的连接
     */
    public static final int SSE_MAX_CONNECTIONS_PER_RECEIVER = 5;
}
