package com.newzkl.platform.plugin.notification.action.controller;

import com.newzkl.platform.base.common.core.model.exception.BaseErrorCode;
import com.newzkl.platform.base.common.core.model.exception.ThrowsException;
import com.newzkl.platform.plugin.notification.action.stream.SseConnectionRegistry;
import com.newzkl.platform.plugin.notification.model.vo.NotificationReceiverVO;
import lombok.RequiredArgsConstructor;
import org.springframework.http.MediaType;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.servlet.mvc.method.annotation.SseEmitter;

/**
 * 站内信实时推送控制器
 *
 * <p>登录用户建立 SSE 连接后, 新发布且对其可见的通知以 {@code notice} 事件推送;
 * 推送尽力而为, 客户端收到事件或重连后应刷新未读数</p>
 *
 * @author KC
 */
@RestController("notificationPluginStreamController")
@RequestMapping("/notification")
@RequiredArgsConstructor
public class NotificationStreamController {

    private final SseConnectionRegistry sseConnectionRegistry;

    /**
     * 订阅站内信推送
     *
     * <p>事件格式 {@code event: notice, data: {"type":"notice","id":通知ID,"category":类别编码,"title":"标题"}};
     * 每 25 秒一条注释心跳, 连接 30 分钟超时后由客户端重连</p>
     *
     * @return SSE 连接
     */
    @GetMapping(value = "/stream", produces = MediaType.TEXT_EVENT_STREAM_VALUE)
    public SseEmitter stream() {
        NotificationReceiverVO receiver = NotificationInboxController.currentReceiver();
        ThrowsException.isTrue(receiver.accountId() == null || receiver.identity() == null,
                BaseErrorCode.USER_NOT_LOGIN, "请先登录");
        return sseConnectionRegistry.register(receiver);
    }
}
