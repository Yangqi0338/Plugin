package com.newzkl.platform.plugin.fission.model.res;

import lombok.Data;

/**
 * 供应链金融授信额度出参
 *
 * <p>供应商端工作台额度区展示: 两产品类型各自固化额度 + 综合授信额度 (两者之和);
 * 已用额度本期前端默认 0, 不入本出参</p>
 *
 * @author noah
 */
@Data
public class ScfFinanceQuotaRes {

    /**
     * 垫资代采授信额度 (万元, 整数)
     */
    private Integer advancePurchaseQuota;
    /**
     * 应收账款融资授信额度 (万元, 整数)
     */
    private Integer receivableFinancingQuota;
    /**
     * 综合授信额度 (万元, 整数, 前两者之和)
     */
    private Integer totalQuota;
}
