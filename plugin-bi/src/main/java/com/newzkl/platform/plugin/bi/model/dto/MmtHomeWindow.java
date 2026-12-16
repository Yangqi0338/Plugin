package com.newzkl.platform.plugin.bi.model.dto;

import com.newzkl.platform.plugin.bi.model.enums.MmtHomePeriod;
import lombok.Data;

import java.io.Serializable;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;

/**
 * MMT 首页统计时间窗口
 *
 * <p>本期含今日并截止查询时刻，上期为紧邻之前的等长完整自然日</p>
 */
@Data
public class MmtHomeWindow implements Serializable {

    /** 统计周期 */
    private MmtHomePeriod period;

    /** 本期开始日(含) */
    private LocalDate currentStartDate;

    /** 本期结束日(含) */
    private LocalDate currentEndDate;

    /** 上期开始日(含) */
    private LocalDate previousStartDate;

    /** 上期结束日(含) */
    private LocalDate previousEndDate;

    /** 本期开始时间(含) */
    private LocalDateTime currentStartTime;

    /** 本期结束时间(含，今日截止查询时刻) */
    private LocalDateTime currentEndTime;

    /** 上期开始时间(含) */
    private LocalDateTime previousStartTime;

    /** 上期结束时间(含) */
    private LocalDateTime previousEndTime;

    /**
     * 按周期与当前时刻生成窗口
     *
     * @param period 统计周期
     * @param now 当前业务时刻
     * @return 统计窗口
     */
    public static MmtHomeWindow of(MmtHomePeriod period, LocalDateTime now) {
        MmtHomePeriod safePeriod = period == null ? MmtHomePeriod.TODAY : period;
        LocalDate today = now.toLocalDate();
        int days = safePeriod.getDays();
        LocalDate currentStart = today.minusDays(days - 1L);
        LocalDate previousEnd = currentStart.minusDays(1L);
        LocalDate previousStart = previousEnd.minusDays(days - 1L);

        MmtHomeWindow window = new MmtHomeWindow();
        window.setPeriod(safePeriod);
        window.setCurrentStartDate(currentStart);
        window.setCurrentEndDate(today);
        window.setPreviousStartDate(previousStart);
        window.setPreviousEndDate(previousEnd);
        window.setCurrentStartTime(currentStart.atStartOfDay());
        window.setCurrentEndTime(now);
        window.setPreviousStartTime(previousStart.atStartOfDay());
        window.setPreviousEndTime(previousEnd.atTime(LocalTime.MAX));
        return window;
    }
}
