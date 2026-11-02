package com.newzkl.platform.plugin.blockchain.domain.adapt.api;

/**
 * 链账户费用出站端口 (plugin-blockchain → biz-finance)
 *
 * <p>上链预扣费与失败返还统一走本端口, 科目固定区块链账户(BLOCK_CHAIN),
 * 动账语义在端口实现内收敛 (上链扣费/上链失败返还); 端口实现落 infrastructure
 * {@code adapt/api} 以 {@code @RpcReference} 调对端 {@code PurseFacade},
 * 单体/微服务可切换</p>
 */
public interface ChainAccountApi {

    /**
     * 预扣链账户上链费用 (false=余额不足/科目缺失/动账失败, 失败语义由调用方决定)
     */
    boolean deductFee(Long accountId, Integer accountType, Long feeCent, String bizNo, String remark);

    /**
     * 返还预扣的链账户上链费用 (上链失败回补; 返还失败不抛错只记日志, 由对账兜底)
     */
    void refundFee(Long accountId, Integer accountType, Long feeCent, String bizNo, String remark);
}
