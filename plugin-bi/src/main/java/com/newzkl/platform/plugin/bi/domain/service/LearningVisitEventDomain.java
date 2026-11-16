package com.newzkl.platform.plugin.bi.domain.service;

import java.time.LocalDateTime;

/**
 * 学习内容访问事件领域(BI 侧)
 *
 * <p>一次访问事件 fan-out 写 PV/UV 两张宽表: PV 每次访问一行(事件ID 幂等),
 * UV 按账号×内容×统计日去重一行(业务键幂等), UV 首次命中触发热度累加</p>
 */
public interface LearningVisitEventDomain {

    /**
     * 处理学习内容访问事件
     *
     * @param courseId   学习内容主键
     * @param accountId  访问人账号ID, 为空只记 PV 不计 UV
     * @param visitTime  访问时间(业务发生时间), 为空退化取消费时间
     * @param eventId    生产端本地消息ID(PV 行幂等键)
     */
    void onVisit(Long courseId, Long accountId, LocalDateTime visitTime, String eventId);
}
