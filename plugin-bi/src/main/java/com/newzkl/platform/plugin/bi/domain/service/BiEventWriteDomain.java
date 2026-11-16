package com.newzkl.platform.plugin.bi.domain.service;

import com.newzkl.platform.base.common.ddd.model.enums.account.AccountEnum;
import com.newzkl.platform.plugin.bi.infrastructure.entity.BIBaseDO;
import com.newzkl.platform.plugin.bi.model.enums.BiEventType;

import java.time.LocalDateTime;

/**
 * BI 宽表写入领域服务
 *
 * <p>所有 client 的事件领域服务共用本服务写入: 统一填充公共字段(client/userId/eventType/eventTime)
 * 并按业务日路由到实时宽表或日宽表 —— 一份代码, 不按 client 各复制一份</p>
 */
public interface BiEventWriteDomain {

    /**
     * 填充公共字段后按业务日路由写入宽表
     *
     * <p>路由规则: eventTime 为今天 → 实时宽表; 早于今天 → 该业务日的日宽表(迟到数据不污染当天口径);
     * 晚于今天 → 实时宽表并告警(可能为服务器时钟不一致, 不丢弃)</p>
     *
     * <p>事件ID 是幂等键: 缺失则告警并跳过写入; 重复投递时插入被忽略, 记告警日志 —— 幂等命中不是故障</p>
     *
     * <p>事实单据主键(factId) 用于明细追溯: 取该事件对应的一笔业务事实主键(订单/售后单/结算单/
     * 工单/SPU/账号等), 退款类事件取售后单主键而非订单主键, 渠道分润取来源结算单据标识,
     * 供货售出取订单主键、供货退款取售后单主键; 早期消息缺失字段时为 null, 告警但继续写入
     * —— 不影响聚合口径</p>
     *
     * @param entity     待写入实体, 业务字段须已设置
     * @param client     统计端
     * @param userId     归属主体(供应商/门店等账号), 无主体维度时为 null
     * @param factId     事实单据主键(明细追溯), 无单一事实主键的事件为 null
     * @param eventType  事件类型
     * @param occurredAt 业务真实发生时间, 为 null 时退化为消费时间并告警
     * @param eventId    事件ID, 空则告警跳过
     * @return 是否真正写入(首次插入); false = 幂等命中(同 eventId 已入库)或缺 eventId 拒写
     */
    boolean write(BIBaseDO entity, AccountEnum.Client client, Long userId, Long factId, BiEventType eventType,
                  LocalDateTime occurredAt, String eventId);
}
