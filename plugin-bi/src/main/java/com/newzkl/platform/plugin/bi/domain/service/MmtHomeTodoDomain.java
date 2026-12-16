package com.newzkl.platform.plugin.bi.domain.service;

import com.newzkl.platform.plugin.bi.model.res.admin.MmtHomeTodoRes;

import java.time.LocalDateTime;

/**
 * MMT 首页待办事项统计领域
 */
public interface MmtHomeTodoDomain {

    /**
     * 汇总六项待办事项
     *
     * @param now 当前业务时刻
     * @return 待办事项统计结果
     */
    MmtHomeTodoRes todo(LocalDateTime now);
}
