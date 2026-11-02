package com.newzkl.platform.plugin.blockchain.domain.adapt.api;

import com.newzkl.platform.plugin.blockchain.model.enums.DeductResult;

/**
 * 链账户费用出站端口 (plugin-blockchain → biz-finance)
 *
 */
public interface ChainAccountApi {

    /**
     * 预扣链账户上链费用 (结果三分: SUCCESS 动账生效 / INSUFFICIENT 明确未扣到 / UNKNOWN 结果未知需对账,
     * UNKNOWN 语义由调用方决定且禁止换号重试, 见 {@link DeductResult})
     */
    DeductResult deductFee(Long accountId, Integer accountType, Long feeCent, String bizNo, String remark);

    /**
     * 返还预扣的链账户上链费用 (上链失败回补; 返还失败不抛错只记日志, 由对账兜底)
     */
    void refundFee(Long accountId, Integer accountType, Long feeCent, String bizNo, String remark);
}
