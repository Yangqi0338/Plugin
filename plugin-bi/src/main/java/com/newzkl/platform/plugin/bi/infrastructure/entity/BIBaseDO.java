package com.newzkl.platform.plugin.bi.infrastructure.entity;

import com.newzkl.platform.base.common.core.mybatis.entity.BaseIdDO;
import com.newzkl.platform.base.common.ddd.model.enums.account.AccountEnum;
import com.newzkl.platform.plugin.bi.model.enums.BiEventType;
import lombok.Data;
import lombok.EqualsAndHashCode;
import org.dromara.autotable.annotation.ColumnType;
import org.dromara.autotable.annotation.Index;
import org.dromara.autotable.annotation.enums.IndexTypeEnum;
import org.dromara.autotable.annotation.mysql.MysqlTypeConstant;

import java.time.LocalDateTime;

/**
 * BI 宽表抽象基类
 *
 * <p>所有宽表实体继承此类, 实时表和日表共享公共维度与事件字段。</p>
 */
@EqualsAndHashCode(callSuper = true)
@Data
public abstract class BIBaseDO extends BaseIdDO {

    /** 统计所属端
     */
    @ColumnType(value = MysqlTypeConstant.VARCHAR, length = 64)
    protected AccountEnum.Client client;

    /** 用户ID(如果统计到用户粒度)
     */
    @Index(name = "user_id")
    protected Long userId;

    /** 事件类型(枚举)
     */
    @ColumnType(value = MysqlTypeConstant.VARCHAR, length = 64)
    protected BiEventType eventType;

    /** 事件时间
     */
    protected LocalDateTime eventTime;

    /** 事实单据主键(明细追溯)
     * @ext 取该事件对应的一笔业务事实主键(订单/售后单/结算单/工单/SPU/账号等),
     * 渠道分润取来源结算单据标识, 供货售出取订单主键、供货退款取售后单主键;
     * 早期消息缺失字段时为 null, 告警但继续写入, 不影响聚合口径;
     * 与 eventId(幂等键, 生产端本地消息 id)语义不同
     */
    protected Long factId;

    /** 事件ID(数据库级幂等键: 取生产端本地消息 id, 每张宽表该列唯一)
     * @ext 唯一索引名为 auto_idx_event_id
     */
    @Index(name = "event_id", type = IndexTypeEnum.UNIQUE)
    protected String eventId;
}
