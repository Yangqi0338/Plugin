package com.newzkl.platform.plugin.notification.domain.service;

import com.newzkl.platform.plugin.notification.model.event.AiTaskFinishEvent;
import com.newzkl.platform.plugin.notification.model.event.DynamicOnChainEvent;
import com.newzkl.platform.plugin.notification.model.event.DynamicVerifyEvent;

import java.time.LocalDate;

/**
 * 智能可信动态写入域
 *
 * @author noah
 */
public interface DynamicDomain {

    /**
     * 上链事件转写动态
     *
     * <p>按事件业务类型映射 1..N 条动态(逐条可见 + 统计隐藏原始行); 幂等, 异常自兜不影响调用方</p>
     *
     * @param event 上链成功事件
     */
    void collectOnChain(DynamicOnChainEvent event);

    /**
     * 核验事件转写动态
     *
     * <p>按存证业务类型映射, 仅核验通过产生动态; 幂等, 异常自兜不影响调用方</p>
     *
     * @param event 存证核验事件
     */
    void collectVerify(DynamicVerifyEvent event);

    /**
     * AI 任务完成事件转写动态
     *
     * <p>按完成事件场景映射 1..N 条动态(逐条可见 + 统计隐藏原始行); 幂等, 异常自兜不影响调用方</p>
     *
     * @param event AI 任务完成事件
     */
    void collectAi(AiTaskFinishEvent event);

    /**
     * 单日统计汇总
     *
     * <p>对全部单日统计类型聚合当日隐藏原始行, 写入或刷新汇总行; 幂等可重跑</p>
     *
     * @param date 统计日期
     */
    void summarize(LocalDate date);
}
