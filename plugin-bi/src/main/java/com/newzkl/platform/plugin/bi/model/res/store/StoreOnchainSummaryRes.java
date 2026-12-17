package com.newzkl.platform.plugin.bi.model.res.store;

import lombok.Data;

import java.io.Serializable;
import java.math.BigDecimal;

/**
 * 门店上链统计出参 (数字门店 App 链上证书 tab 统计卡片)
 *
 * <p>数据源 bi_dataset_record (上链成功事件经 BI 消费落库, 含门店维度);
 * 口径见数据指标文档: 交易节点=已成功上链业务事件数按业务事件 ID 去重, 上链失败/重试不重复计数;
 * 可信存证=门店 6 类数据集数量合计; 核验通过率当前版本默认 100%</p>
 *
 * @author noah
 */
@Data
public class StoreOnchainSummaryRes implements Serializable {

    /**
     * 交易节点数 (已成功上链业务事件数, 按 bizType+bizNo 去重, 上链失败/重试不重复计数)
     */
    private Long tradeNodes;

    /**
     * 可信存证数 (门店 6 类数据集数量合计)
     */
    private Long trustedEvidence;

    /**
     * 核验通过率 (当前版本默认 100)
     */
    private BigDecimal verifyPassRate;

    /**
     * 全零统计 (fail-closed 或无数据)
     *
     * @return 统计出参, 交易节点/可信存证为 0, 核验通过率默认 100
     */
    public static StoreOnchainSummaryRes empty() {
        StoreOnchainSummaryRes res = new StoreOnchainSummaryRes();
        res.setTradeNodes(0L);
        res.setTrustedEvidence(0L);
        res.setVerifyPassRate(BigDecimal.valueOf(100));
        return res;
    }
}
