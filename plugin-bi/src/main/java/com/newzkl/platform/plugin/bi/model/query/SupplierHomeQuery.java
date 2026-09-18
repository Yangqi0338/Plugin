package com.newzkl.platform.plugin.bi.model.query;

import cn.hutool.core.date.DateTime;
import com.newzkl.platform.base.common.ddd.model.query.QuerySupport;
import lombok.Data;
import lombok.EqualsAndHashCode;

import java.time.LocalDateTime;

/**
 * 供应商 HOME 查询
 */
@EqualsAndHashCode(callSuper = true)
@Data
public class SupplierHomeQuery extends QuerySupport {

    /**
     * 供应商账号ID(数据隔离维度, 由应用层用当前登录账号注入)
     */
    private Long userId;

    /** 开始时间(含) */
    private LocalDateTime startTime;

    /** 结束时间(含) */
    private LocalDateTime endTime;
}
