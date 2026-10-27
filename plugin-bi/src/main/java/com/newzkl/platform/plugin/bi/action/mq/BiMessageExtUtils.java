package com.newzkl.platform.plugin.bi.action.mq;

import cn.hutool.core.map.MapUtil;
import com.newzkl.platform.base.common.core.mq.model.enums.MQEnum;

import java.util.Map;

/**
 * BI 消费者消息附加属性工具
 *
 * <p>从消息附加属性中取事件ID。</p>
 */
public final class BiMessageExtUtils {

    private BiMessageExtUtils() {
    }

    /**
     * 取事件ID
     *
     * @param extMap 消息附加属性
     * @return 事件ID字符串; 缺失时可能为 null(写入侧会告警并跳过)
     */
    public static String eventId(Map<String, Object> extMap) {
        return MapUtil.getStr(extMap, MQEnum.LOCAL_MESSAGE_ID_KEY);
    }
}
