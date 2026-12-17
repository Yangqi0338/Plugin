package com.newzkl.platform.plugin.bi.model.res.channel;

import lombok.Data;

import java.io.Serializable;

/**
 * 数据集趋势项出参 (近 N 天逐日新增)
 */
@Data
public class DatasetTrendItemRes implements Serializable {

    /**
     * 日期 (yyyy-MM-dd)
     */
    private String date;

    /**
     * 当日新增数据条数
     */
    private Long count;
}
