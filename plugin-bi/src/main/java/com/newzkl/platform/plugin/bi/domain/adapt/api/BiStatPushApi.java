package com.newzkl.platform.plugin.bi.domain.adapt.api;

/**
 * BI 统计推送触发出站端口
 *
 * <p>管理后台触发推送: 广播"推送最新统计帧"信号, 各实例清缓存重聚合后推给自己的 SSE 连接</p>
 */
public interface BiStatPushApi {

    /**
     * 发布推送触发信号
     *
     * <p>仅信号, 不携带数据; 实现不得抛出异常</p>
     */
    void publishPush();
}
