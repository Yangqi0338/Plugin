package com.newzkl.platform.plugin.bi.model.res.admin;

import lombok.Data;

import java.io.Serializable;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.ArrayList;
import java.util.List;

/**
 * 存证链核验查询统计
 *
 * <p>对应原型「核验查询统计」区块: 今日核验/较昨日、今日与累计通过率、
 * 今日与累计异常拦截、核验渠道分布。</p>
 */
@Data
public class VerifyQueryStatRes implements Serializable {

    /** 今日核验次数(次) */
    private Long todayVerifyCount;

    /** 昨日核验次数(次) */
    private Long yesterdayVerifyCount;

    /** 今日核验通过率(%), 保留 2 位小数 */
    private BigDecimal todayPassRate;

    /** 累计核验通过率(%), 保留 2 位小数 */
    private BigDecimal totalPassRate;

    /** 今日异常拦截次数(次) */
    private Long todayBlockedCount;

    /** 累计异常拦截次数(次) */
    private Long totalBlockedCount;

    /** 核验渠道分布(累计) */
    private List<VerifyChannelItemRes> channelDistribution = new ArrayList<>();

    /**
     * 今日核验较昨日提升比(%)
     *
     * @ext 保留 1 位小数; 昨日为 0 或无数据返回 null
     */
    public BigDecimal getTodayVerifyMom() {
        if (todayVerifyCount == null || yesterdayVerifyCount == null || yesterdayVerifyCount == 0) {
            return null;
        }
        return BigDecimal.valueOf(todayVerifyCount - yesterdayVerifyCount)
                .multiply(BigDecimal.valueOf(100))
                .divide(BigDecimal.valueOf(yesterdayVerifyCount), 1, RoundingMode.HALF_UP);
    }
}
