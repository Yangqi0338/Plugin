package com.newzkl.platform.plugin.bi.domain.service;

import com.newzkl.platform.plugin.bi.model.enums.BiClientEventType;

import java.time.LocalDateTime;

/**
 * 客户端 BI 事件领域服务
 *
 * <p>客户端上报事件按事件类型分流写宽表, 不新增 MQ 链路</p>
 */
public interface BiClientEventDomain {

    /**
     * 上报客户端事件
     *
     * @param eventType  客户端事件类型
     * @param spuId      商品主键
     * @param visitorId  访客会员账号
     * @param occurredAt 业务发生时间
     */
    void report(BiClientEventType eventType, Long spuId, Long visitorId, LocalDateTime occurredAt);
}
