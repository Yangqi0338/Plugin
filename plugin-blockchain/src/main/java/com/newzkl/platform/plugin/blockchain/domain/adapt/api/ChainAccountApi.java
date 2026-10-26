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
     * 预扣链账户上链费用
     *
     * <p>余额不足或科目缺失时扣费失败, 返回 false 由调用方决定失败语义</p>
     *
     * @param accountId   账号ID (链账户表 account_id)
     * @param accountType 客户类型 (链账户口径 0会员 1供应商 2渠道商 3快快通渠道商)
     * @param feeCent     费用 (分)
     * @param bizNo       业务单号 (存证编号, 供对账与幂等追溯)
     * @param remark      备注 (流水展示)
     * @return true=扣费成功; false=余额不足/科目缺失/动账失败
     */
    boolean deductFee(Long accountId, Integer accountType, Long feeCent, String bizNo, String remark);

    /**
     * 返还预扣的链账户上链费用
     *
     * <p>上链失败回补用; 返还失败不抛错只记日志, 由对账兜底</p>
     *
     * @param accountId   账号ID (链账户表 account_id)
     * @param accountType 客户类型 (链账户口径 0会员 1供应商 2渠道商 3快快通渠道商)
     * @param feeCent     费用 (分, 与预扣额一致)
     * @param bizNo       业务单号 (存证编号)
     * @param remark      备注 (流水展示)
     */
    void refundFee(Long accountId, Integer accountType, Long feeCent, String bizNo, String remark);
}
