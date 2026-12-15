package com.newzkl.platform.plugin.bi.action.stream;

import com.newzkl.platform.plugin.bi.model.constant.BiStatConstant;
import com.newzkl.platform.plugin.bi.model.res.platform.PlatformHomePageRes;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Component;
import org.springframework.web.servlet.mvc.method.annotation.SseEmitter;

import java.io.IOException;
import java.util.List;
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.function.Supplier;

/**
 * BI 统计推送本实例 SSE 连接表
 *
 * <p>数字底座首页为平台级全局口径, 所有连接推送同一帧快照, 不按账号分组;
 * 连接完成、超时、出错或发送失败即移出; 单实例连接数超出
 * {@link BiStatConstant#SSE_MAX_CONNECTIONS} 时关闭最早的</p>
 */
@Slf4j
@Component
public class BiStatSseRegistry {

    private final List<SseEmitter> emitters = new CopyOnWriteArrayList<>();

    private final Supplier<SseEmitter> emitterFactory;

    /**
     * 按默认超时创建连接表
     */
    public BiStatSseRegistry() {
        this(() -> new SseEmitter(BiStatConstant.SSE_TIMEOUT_MILLIS));
    }

    /**
     * 指定连接工厂的连接表
     *
     * @param emitterFactory SSE 连接工厂
     */
    BiStatSseRegistry(Supplier<SseEmitter> emitterFactory) {
        this.emitterFactory = emitterFactory;
    }

    /**
     * 登记新连接
     *
     * @return SSE 连接
     */
    public SseEmitter register() {
        SseEmitter emitter = emitterFactory.get();
        emitter.onCompletion(() -> remove(emitter));
        emitter.onTimeout(() -> remove(emitter));
        emitter.onError(e -> remove(emitter));
        while (emitters.size() >= BiStatConstant.SSE_MAX_CONNECTIONS) {
            SseEmitter oldest = emitters.removeFirst();
            oldest.complete();
        }
        emitters.add(emitter);
        return emitter;
    }

    /**
     * 向全部连接推送最新统计快照
     *
     * @param frame 最新帧
     */
    public void broadcast(PlatformHomePageRes frame) {
        emitters.forEach(emitter -> send(emitter, frame));
    }

    /**
     * 向单连接发送快照(连接建立时的首帧)
     *
     * @param emitter SSE 连接
     * @param frame   统计快照
     */
    public void sendTo(SseEmitter emitter, PlatformHomePageRes frame) {
        send(emitter, frame);
    }

    /**
     * 向全部连接发送心跳
     *
     * <p>注释帧, 客户端不触发事件, 仅防代理因空闲断流</p>
     */
    public void heartbeat() {
        emitters.forEach(emitter -> {
            try {
                emitter.send(SseEmitter.event().comment("ping"));
            } catch (IOException | IllegalStateException e) {
                remove(emitter);
                emitter.completeWithError(e);
            }
        });
    }

    /**
     * 当前连接总数
     *
     * @return 连接数
     */
    public int size() {
        return emitters.size();
    }

    private void send(SseEmitter emitter, PlatformHomePageRes frame) {
        try {
            emitter.send(SseEmitter.event().name("stat").data(frame, MediaType.APPLICATION_JSON));
        } catch (IOException | IllegalStateException e) {
            log.debug("BI 统计 SSE 连接发送失败, 移出连接表");
            remove(emitter);
            emitter.completeWithError(e);
        }
    }

    private void remove(SseEmitter emitter) {
        emitters.remove(emitter);
    }
}
