package com.newzkl.platform.plugin.bi.action.stream;

import com.newzkl.platform.plugin.bi.model.constant.BiStatConstant;
import com.newzkl.platform.plugin.bi.model.res.store.StoreDataflowRes;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Component;
import org.springframework.web.servlet.mvc.method.annotation.SseEmitter;

import java.io.IOException;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.function.Supplier;
import java.util.stream.Collectors;

/**
 * 门店经营数据推送本实例 SSE 连接表
 *
 * <p>数字门店端「经营数据流」主标块按门店分帧, 连接表按 storeId 分组(同店多连接全推同一帧);
 * 连接完成、超时、出错或发送失败即移出; 单店连接数超出
 * {@link BiStatConstant#SSE_MAX_CONNECTIONS} 时关闭该店最早的</p>
 *
 * @author noah
 */
@Slf4j
@Component
public class StoreStatSseRegistry {

    /**
     * 单条 SSE 连接(所属门店 + 登录账号 + 连接)
     *
     * @param storeId   门店ID
     * @param accountId 登录账号ID(重聚合时清该账号缓存键/上链 2 项数据隔离)
     * @param emitter   SSE 连接
     */
    private record StoreConnection(Long storeId, Long accountId, SseEmitter emitter) {
    }

    private final List<StoreConnection> connections = new CopyOnWriteArrayList<>();

    private final Supplier<SseEmitter> emitterFactory;

    /**
     * 按默认超时创建连接表
     */
    public StoreStatSseRegistry() {
        this(() -> new SseEmitter(BiStatConstant.SSE_TIMEOUT_MILLIS));
    }

    /**
     * 指定连接工厂的连接表
     *
     * @param emitterFactory SSE 连接工厂
     */
    StoreStatSseRegistry(Supplier<SseEmitter> emitterFactory) {
        this.emitterFactory = emitterFactory;
    }

    /**
     * 登记新连接
     *
     * @param storeId   门店ID
     * @param accountId 登录账号ID
     * @return SSE 连接
     */
    public SseEmitter register(Long storeId, Long accountId) {
        SseEmitter emitter = emitterFactory.get();
        emitter.onCompletion(() -> remove(emitter));
        emitter.onTimeout(() -> remove(emitter));
        emitter.onError(e -> remove(emitter));
        closeOverflow(storeId);
        connections.add(new StoreConnection(storeId, accountId, emitter));
        return emitter;
    }

    /**
     * 向指定门店全部连接推送最新数据流帧
     *
     * @param storeId 门店ID
     * @param frame   最新帧
     */
    public void broadcast(Long storeId, StoreDataflowRes frame) {
        connections.stream()
                .filter(connection -> connection.storeId().equals(storeId))
                .forEach(connection -> send(connection, frame));
    }

    /**
     * 向单连接发送数据流帧(连接建立时的首帧)
     *
     * @param emitter SSE 连接
     * @param frame   数据流帧
     */
    public void sendTo(SseEmitter emitter, StoreDataflowRes frame) {
        connections.stream()
                .filter(connection -> connection.emitter() == emitter)
                .findFirst()
                .ifPresent(connection -> send(connection, frame));
    }

    /**
     * 当前有连接的门店及各店登录账号集合(推送遍历快照)
     *
     * @return storeId → 该店连接的账号ID集合
     */
    public Map<Long, Set<Long>> connectedAccountsByStore() {
        return connections.stream()
                .collect(Collectors.groupingBy(StoreConnection::storeId,
                        Collectors.mapping(StoreConnection::accountId, Collectors.toSet())));
    }

    /**
     * 向全部连接发送心跳
     *
     * <p>注释帧, 客户端不触发事件, 仅防代理因空闲断流</p>
     */
    public void heartbeat() {
        connections.forEach(connection -> {
            try {
                connection.emitter().send(SseEmitter.event().comment("ping"));
            } catch (IOException | IllegalStateException e) {
                remove(connection.emitter());
                connection.emitter().completeWithError(e);
            }
        });
    }

    /**
     * 当前连接总数
     *
     * @return 连接数
     */
    public int size() {
        return connections.size();
    }

    /**
     * 关闭指定门店超限的最早连接
     *
     * @param storeId 门店ID
     */
    private void closeOverflow(Long storeId) {
        while (connections.stream().filter(connection -> connection.storeId().equals(storeId)).count()
                >= BiStatConstant.SSE_MAX_CONNECTIONS) {
            connections.stream()
                    .filter(connection -> connection.storeId().equals(storeId))
                    .findFirst()
                    .ifPresent(oldest -> {
                        remove(oldest.emitter());
                        oldest.emitter().complete();
                    });
        }
    }

    private void send(StoreConnection connection, StoreDataflowRes frame) {
        try {
            connection.emitter()
                    .send(SseEmitter.event().name("dataflow").data(frame, MediaType.APPLICATION_JSON));
        } catch (IOException | IllegalStateException e) {
            log.debug("门店经营数据 SSE 连接发送失败, 移出连接表, storeId={}", connection.storeId());
            remove(connection.emitter());
            connection.emitter().completeWithError(e);
        }
    }

    private void remove(SseEmitter emitter) {
        connections.removeIf(connection -> connection.emitter() == emitter);
    }
}
