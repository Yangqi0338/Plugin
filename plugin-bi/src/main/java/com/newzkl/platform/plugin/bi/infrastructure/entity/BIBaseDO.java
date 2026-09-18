package com.newzkl.platform.plugin.bi.infrastructure.entity;

import com.newzkl.platform.base.common.core.mybatis.entity.BaseIdDO;
import com.newzkl.platform.base.common.ddd.model.enums.account.AccountEnum;
import com.newzkl.platform.plugin.bi.model.enums.BiEventType;
import com.newzkl.platform.plugin.bi.model.annotation.BITableName;
import lombok.Data;
import lombok.EqualsAndHashCode;

import java.time.LocalDateTime;

/**
 * BI 宽表抽象基类
 *
 * <p>所有宽表实体继承此类, 通过 {@link BITableName}
 * 标注客户端类型, AutoTable 自动生成 dws_realtime_* / dws_day_* 两张表。
 * 日表自动增加 bizDate 字段(不在本类中, 由 AutoTable 生成时附加)。</p>
 */
@EqualsAndHashCode(callSuper = true)
@Data
public abstract class BIBaseDO extends BaseIdDO {

    /** 统计所属端
     */
    private AccountEnum.Client client;

    /** 用户ID(如果统计到用户粒度)
     */
    private Long userId;

    /** 事件类型(枚举)
     */
    private BiEventType eventType;

    /** 事件时间
     */
    private LocalDateTime eventTime;

    /** 事实单据主键(明细追溯)
     * @ext 取该事件对应的一笔业务事实主键(订单/售后单/结算单/工单/SPU/账号等),
     * 渠道分润取来源结算单据标识, 供货售出取订单主键、供货退款取售后单主键;
     * 早期消息缺失字段时为 null, 告警但继续写入, 不影响聚合口径;
     * 与 eventId(幂等键, 生产端本地消息 id)语义不同
     */
    private Long factId;

    /** 事件ID(数据库级幂等键: 取生产端本地消息 id, 每张宽表 uk_event_id 唯一)
     */
    private String eventId;
}
