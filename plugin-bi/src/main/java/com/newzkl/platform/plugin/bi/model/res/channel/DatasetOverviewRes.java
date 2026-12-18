package com.newzkl.platform.plugin.bi.model.res.channel;

import lombok.Data;

import java.io.Serializable;

/**
 * 数据集明细页概览出参
 *
 * <p>数据维度/字段完整率/更新频率/展示方式为前端写死, 接口只回累计与月新增两个动态指标
 * 及可信存证记录卡片</p>
 */
@Data
public class DatasetOverviewRes implements Serializable {

    /**
     * 累计数据记录
     */
    private Long total;

    /**
     * 较上月新增 (本月 1 日至今累计新增)
     */
    private Long monthNew;

    /**
     * 可信存证记录卡片 (未确定门店时为 null, 前端隐藏该区块)
     */
    private DatasetEvidenceCardRes evidence;
}
