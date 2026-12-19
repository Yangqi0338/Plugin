package com.newzkl.platform.plugin.bi.model.constant;

/**
 * BI 统计推送常量
 */
public final class BiStatConstant {

    private BiStatConstant() {
    }

    /**
     * 统计推送广播主题
     *
     * @ext Redisson RTopic 名, 消息体为布尔信号(仅信号无数据);
     * 管理后台触发推送时发布, 各实例收到后清缓存重聚合并推帧, 与 MQ 数据变动无关
     */
    public static final String STAT_PUSH_TOPIC = "bi:stat:push";

    /**
     * 门店经营数据推送广播主题
     *
     * @ext Redisson RTopic 名, 消息体为布尔信号(仅信号无数据);
     * 门店累加任务抽中 dataflow 类指标时发布, 各实例对本实例有 SSE 连接的门店
     * 清缓存重聚合后按店推帧, 与 MQ 数据变动无关
     */
    public static final String STORE_STAT_PUSH_TOPIC = "bi:store:stat:push";

    /**
     * SSE 连接超时毫秒数
     *
     * @ext 30 分钟, 超时后客户端自行重连
     */
    public static final long SSE_TIMEOUT_MILLIS = 30 * 60 * 1000L;

    /**
     * SSE 心跳间隔秒数
     *
     * @ext 注释帧防代理空闲断流
     */
    public static final long SSE_HEARTBEAT_SECONDS = 25L;

    /**
     * 单实例最大 SSE 连接数
     *
     * @ext 超出时关闭最早的连接(全平台一帧, 连接无账号差异)
     */
    public static final int SSE_MAX_CONNECTIONS = 500;
}
