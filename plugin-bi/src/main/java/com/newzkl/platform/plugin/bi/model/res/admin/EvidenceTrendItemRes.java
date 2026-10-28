package com.newzkl.platform.plugin.bi.model.res.admin;

import lombok.Data;

import java.io.Serializable;

/**
 * 存证趋势数据点
 */
@Data
public class EvidenceTrendItemRes implements Serializable {

    /** 日期(MM-dd) */
    private String date;

    /** 当日存证数(条) */
    private Long count;
}
