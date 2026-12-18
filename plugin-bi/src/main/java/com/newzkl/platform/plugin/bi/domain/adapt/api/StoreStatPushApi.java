package com.newzkl.platform.plugin.bi.domain.adapt.api;

/**
 * 门店经营数据推送触发出站端口
 *
 * <p>门店数据累加任务抽中 dataflow 类指标后触发: 广播"推送最新门店经营数据流帧"信号,
 * 各实例对本实例有 SSE 连接的门店清缓存重聚合(真实+演示)后按店推帧</p>
 *
 * @author noah
 */
public interface StoreStatPushApi {

    /**
     * 发布门店经营数据推送触发信号
     *
     * <p>仅信号, 不携带数据; 实现不得抛出异常</p>
     */
    void publishPush();
}
