package com.newzkl.platform.plugin.bi.model.res.admin;

import lombok.Data;

import java.io.Serializable;
import java.math.BigDecimal;
import java.math.RoundingMode;

/**
 * 存证链总览统计
 *
 * <p>对应原型「总览统计」区块: 累计存证、今日/昨日存证、已签发证书、累计核验查询。</p>
 */
@Data
public class BlockchainOverviewRes implements Serializable {

    /** 累计存证总量(条) */
    private Long totalEvidenceCount;

    /** 今日存证(条) */
    private Long todayEvidenceCount;

    /** 昨日存证(条) */
    private Long yesterdayEvidenceCount;

    /** 已签发证书总量(张) */
    private Long totalCertCount;

    /** 累计核验查询(次) */
    private Long totalVerifyCount;

    /**
     * 今日存证较昨日提升比(%)
     *
     * @ext 保留 1 位小数; 昨日为 0 或无数据返回 null
     */
    public BigDecimal getTodayEvidenceMom() {
        if (todayEvidenceCount == null || yesterdayEvidenceCount == null || yesterdayEvidenceCount == 0) {
            return null;
        }
        return BigDecimal.valueOf(todayEvidenceCount - yesterdayEvidenceCount)
                .multiply(BigDecimal.valueOf(100))
                .divide(BigDecimal.valueOf(yesterdayEvidenceCount), 1, RoundingMode.HALF_UP);
    }
}
