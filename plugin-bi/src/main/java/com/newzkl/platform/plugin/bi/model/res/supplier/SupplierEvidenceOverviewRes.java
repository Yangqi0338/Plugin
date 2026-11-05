package com.newzkl.platform.plugin.bi.model.res.supplier;

import lombok.Data;

import java.io.Serializable;
import java.math.BigDecimal;
import java.math.RoundingMode;

/**
 * 供应商存证链总览统计
 *
 * <p>对应供应商总页面「总览统计」区块: 累计存证、今日/昨日存证、已签发证书、累计核验查询</p>
 */
@Data
public class SupplierEvidenceOverviewRes implements Serializable {

    /**
     * 累计存证总量
     *
     * @ext 单位条
     */
    private Long totalEvidenceCount;

    /**
     * 今日存证
     *
     * @ext 单位条
     */
    private Long todayEvidenceCount;

    /**
     * 昨日存证
     *
     * @ext 单位条
     */
    private Long yesterdayEvidenceCount;

    /**
     * 已签发证书总量
     *
     * @ext 单位张
     */
    private Long totalCertCount;

    /**
     * 累计核验查询
     *
     * @ext 单位次
     */
    private Long totalVerifyCount;

    /**
     * 今日存证较昨日提升比
     *
     * <p>保留 1 位小数, 昨日为 0 或无数据返回 null</p>
     *
     * @return 提升比, 单位 %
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
