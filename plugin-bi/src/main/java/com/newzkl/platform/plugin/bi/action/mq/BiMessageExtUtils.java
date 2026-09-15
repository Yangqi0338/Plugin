package com.newzkl.platform.plugin.bi.action.mq;

import cn.hutool.core.map.MapUtil;
import com.newzkl.platform.base.common.core.mq.model.enums.MQEnum;

import java.util.Map;

/**
 * BI 消费者消息附加属性工具
 *
 * <p>事件ID(数据库级幂等键)的来源统一在这里: 生产端 {@code AbstractMQProducer.buildMessage} 把本地消息 id
 * 挂到消息属性 {@link MQEnum#LOCAL_MESSAGE_ID_KEY} 上, 消费端从 extMap 取(extMap 已合并消息属性)。
 * outbox 重投递复用同一条本地消息, 因此同一事件的重投递拿到同一个 eventId → 宽表 {@code uk_event_id}
 * 挡住重复写入</p>
 */
public final class BiMessageExtUtils {

    private BiMessageExtUtils() {
    }

    /**
     * 取事件ID
     *
     * @param extMap 消息附加属性
     * @return 本地消息 id 字符串; 非 outbox 通道可能为 null(写入侧会告警并跳过, 不会写出无法幂等的行)
     */
    public static String eventId(Map<String, Object> extMap) {
        return MapUtil.getStr(extMap, MQEnum.LOCAL_MESSAGE_ID_KEY);
    }
}
