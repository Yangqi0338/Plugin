package com.newzkl.platform.plugin.fission.model.dto;

import com.newzkl.platform.plugin.fission.model.enums.ScfFinanceTypeEnum;
import lombok.Data;

/**
 * 供应链金融授信额度
 *
 * <p>供应商维度每产品类型一条, 存 scf_finance_quota 表: 首次查询时随机初始化
 * (30-100 万整数) 并落库固化, 此后不再变化</p>
 *
 * @author noah
 */
@Data
public class ScfFinanceQuota {

    /**
     * 主键
     */
    private Long id;
    /**
     * 供应商账号ID
     */
    private Long accountId;
    /**
     * 金融产品类型
     */
    private ScfFinanceTypeEnum financeType;
    /**
     * 授信额度 (万元, 整数)
     */
    private Integer quotaAmount;
}
