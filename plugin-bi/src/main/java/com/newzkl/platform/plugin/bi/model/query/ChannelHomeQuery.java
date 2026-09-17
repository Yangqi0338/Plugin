package com.newzkl.platform.plugin.bi.model.query;

import cn.hutool.core.date.DateTime;
import com.newzkl.platform.base.common.ddd.model.query.QuerySupport;
import lombok.Data;
import lombok.EqualsAndHashCode;

/**
 * 渠道商 HOME 查询
 */
@EqualsAndHashCode(callSuper = true)
@Data
public class ChannelHomeQuery extends QuerySupport {

    /** 渠道商账号ID
     * @ext 数据隔离维度, 由应用层用当前登录账号注入
     */
    private Long userId;

    /** 开始时间(含) */
    private DateTime startTime;

    /** 结束时间(含) */
    private DateTime endTime;
}
