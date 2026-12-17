package com.newzkl.platform.plugin.bi.model.res.supplier;

import com.newzkl.platform.base.common.ddd.model.enums.blockchain.BlockchainEnum;
import lombok.Data;

import java.io.Serializable;
import java.math.BigDecimal;

/**
 * 供应商存证类型分布项
 */
@Data
public class SupplierEvidenceTypeItemRes implements Serializable {

    /**
     * 存证类型
     */
    private BlockchainEnum.BizType type;

    /**
     * 存证类型名称
     *
     * @ext 取自 {@link BlockchainEnum.BizType#getDesc()}, 未知类型码为空
     */
    private String typeName;

    /**
     * 存证数
     *
     * @ext 单位条
     */
    private Long count;

    /**
     * 占比
     *
     * @ext 单位 %, 保留 2 位小数
     */
    private BigDecimal ratio;
}
