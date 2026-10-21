package com.newzkl.platform.plugin.bi.model.res.admin;

import lombok.Data;

import java.io.Serializable;

/**
 * AI 智能中心 - 概览
 *
 * <p>智能体数量取运行中的生图/生视频模型数; 两个累计值 = 实时表(今天) + 全量日表</p>
 */
@Data
public class AiOverviewRes implements Serializable {

    /** 智能体数量(个)
     */
    private Integer agentCount;

    /** 累计调用次数(次)
     */
    private Integer callCount;

    /** 累计生成内容数量(个)
     */
    private Integer contentCount;
}
