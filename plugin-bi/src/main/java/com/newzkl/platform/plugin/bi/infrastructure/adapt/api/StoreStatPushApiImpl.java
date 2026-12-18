package com.newzkl.platform.plugin.bi.infrastructure.adapt.api;

import com.newzkl.platform.plugin.bi.domain.adapt.api.StoreStatPushApi;
import com.newzkl.platform.plugin.bi.model.constant.BiStatConstant;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.redisson.api.RTopic;
import org.redisson.api.RedissonClient;
import org.springframework.stereotype.Component;

/**
 * 门店经营数据推送触发实现
 *
 * <p>经 Redisson RTopic 广播触发信号, 消息体固定布尔值(仅信号无数据);
 * 非 MQ: 走 Redis pub/sub, 与业务事件链路无关</p>
 *
 * @author noah
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class StoreStatPushApiImpl implements StoreStatPushApi {

    private final RedissonClient redissonClient;

    @Override
    public void publishPush() {
        try {
            RTopic topic = redissonClient.getTopic(BiStatConstant.STORE_STAT_PUSH_TOPIC);
            topic.publish(Boolean.TRUE);
        } catch (RuntimeException e) {
            log.warn("[BI] 门店经营数据推送触发信号发布失败", e);
        }
    }
}
