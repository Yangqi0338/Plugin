package com.newzkl.platform.plugin.bi.model.res.admin;

import lombok.Data;

import java.io.Serializable;

/**
 * 学习内容访问趋势项
 *
 * <p>折线图数据点: 每个元素 = 一个自然日, 含该日访问次数(PV)与访问人数(UV);
 * 区间内无数据的日期补 0, 保证折线连续</p>
 */
@Data
public class LearningVisitTrendItemRes implements Serializable {

    /** 日期(yyyy-MM-dd) */
    private String date;

    /** 当日访问次数(PV)
     */
    private Long pv;

    /** 当日访问人数(UV)
     * @ext 单日内按账号去重; 跨天合计不等于区间 UV(跨天同账号会重复计)
     */
    private Long uv;
}
