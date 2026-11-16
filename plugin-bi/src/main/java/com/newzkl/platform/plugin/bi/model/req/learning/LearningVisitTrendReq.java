package com.newzkl.platform.plugin.bi.model.req.learning;

import lombok.Data;

import java.io.Serializable;
import java.time.LocalDate;

/**
 * 学习内容访问趋势查询请求
 *
 * <p>区间为自然日闭区间; 趋势按天返回区间内每天的 PV/UV</p>
 */
@Data
public class LearningVisitTrendReq implements Serializable {

    /** 开始日期(含)
     * @ext 格式 yyyy-MM-dd; 缺省近 7 日(今天往前 6 天)
     */
    private LocalDate startDate;

    /** 结束日期(含)
     * @ext 格式 yyyy-MM-dd; 缺省今天; 晚于今天按今天钳制
     */
    private LocalDate endDate;
}
