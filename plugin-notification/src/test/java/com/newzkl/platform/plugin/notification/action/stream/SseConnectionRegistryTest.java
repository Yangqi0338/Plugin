package com.newzkl.platform.plugin.notification.action.stream;

import com.newzkl.platform.base.common.ddd.model.enums.account.AccountEnum;
import com.newzkl.platform.plugin.notification.model.dto.Notification;
import com.newzkl.platform.plugin.notification.model.enums.NotificationEnum;
import com.newzkl.platform.plugin.notification.model.vo.NotificationReceiverVO;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.springframework.web.servlet.mvc.method.annotation.SseEmitter;

import java.io.IOException;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Deque;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;

/**
 * {@link SseConnectionRegistry} SSE 连接表测试
 *
 * @author KC
 */
@DisplayName("SSE 连接表")
class SseConnectionRegistryTest {

    /** 渠道商接收方 */
    private static final NotificationReceiverVO CHANNEL =
            new NotificationReceiverVO(90001L, AccountEnum.Identity.CHANNEL, AccountEnum.Client.CHANNEL);

    /** 供应商接收方 */
    private static final NotificationReceiverVO SUPPLIER =
            new NotificationReceiverVO(90002L, AccountEnum.Identity.SUPPLIER, AccountEnum.Client.SUPPLIER);

    /** 待发放的模拟连接 */
    private final Deque<SseEmitter> pending = new ArrayDeque<>();

    /** 已发放的模拟连接 */
    private final List<SseEmitter> issued = new ArrayList<>();

    /** 被测连接表 */
    private SseConnectionRegistry registry;

    @BeforeEach
    void setUp() {
        registry = new SseConnectionRegistry(() -> {
            SseEmitter emitter = pending.isEmpty() ? mock(SseEmitter.class) : pending.pop();
            issued.add(emitter);
            return emitter;
        });
    }

    @Test
    @DisplayName("连接完成、超时、出错时移出连接表")
    void removeOnLifecycle() {
        SseEmitter emitter = registry.register(CHANNEL);
        assertEquals(1, registry.size());

        ArgumentCaptor<Runnable> completion = ArgumentCaptor.forClass(Runnable.class);
        verify(emitter).onCompletion(completion.capture());
        verify(emitter).onTimeout(any());
        verify(emitter).onError(any());
        completion.getValue().run();

        assertEquals(0, registry.size());
    }

    @Test
    @DisplayName("同一接收方超过 5 条连接时关闭最早的")
    void capPerReceiver() {
        for (int i = 0; i < 6; i++) {
            registry.register(CHANNEL);
        }

        assertEquals(5, registry.size());
        verify(issued.getFirst()).complete();
        verify(issued.get(1), never()).complete();
    }

    @Test
    @DisplayName("只向可见连接推送")
    void broadcastVisibleOnly() throws IOException {
        SseEmitter channel = registry.register(CHANNEL);
        SseEmitter supplier = registry.register(SUPPLIER);

        registry.broadcast(filterNotification(List.of(AccountEnum.Identity.CHANNEL)), List.of());

        verify(channel).send(any(SseEmitter.SseEventBuilder.class));
        verify(supplier, never()).send(any(SseEmitter.SseEventBuilder.class));
    }

    @Test
    @DisplayName("推送失败的连接被移出")
    void removeOnSendFailure() throws IOException {
        SseEmitter broken = mock(SseEmitter.class);
        doThrow(new IOException("broken pipe")).when(broken).send(any(SseEmitter.SseEventBuilder.class));
        pending.push(broken);
        registry.register(CHANNEL);
        registry.register(SUPPLIER);

        registry.broadcast(allNotification(), List.of());

        assertEquals(1, registry.size());
    }

    @Test
    @DisplayName("心跳发往全部连接, 失败的连接被移出")
    void heartbeat() throws IOException {
        SseEmitter broken = mock(SseEmitter.class);
        doThrow(new IOException("broken pipe")).when(broken).send(any(SseEmitter.SseEventBuilder.class));
        pending.push(broken);
        registry.register(CHANNEL);
        SseEmitter alive = registry.register(SUPPLIER);

        registry.heartbeat();

        verify(alive).send(any(SseEmitter.SseEventBuilder.class));
        assertEquals(1, registry.size());
    }

    private static Notification filterNotification(List<AccountEnum.Identity> identities) {
        Notification n = allNotification();
        n.setScope(NotificationEnum.Scope.FILTER);
        n.setTargetIdentities(identities);
        n.setTargetClients(List.of());
        return n;
    }

    private static Notification allNotification() {
        return Notification.builder()
                .id(80001L)
                .category(NotificationEnum.Category.NOTICE)
                .title("平台公告")
                .scope(NotificationEnum.Scope.ALL)
                .status(NotificationEnum.Status.PUBLISHED)
                .build();
    }
}
