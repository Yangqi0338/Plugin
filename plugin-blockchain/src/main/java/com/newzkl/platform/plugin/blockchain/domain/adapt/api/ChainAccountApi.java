package com.newzkl.platform.plugin.blockchain.domain.adapt.api;

import com.newzkl.platform.plugin.blockchain.model.enums.DeductResult;

/**
 * 链账户上链次数出站端口 (plugin-blockchain → biz-finance)
 *
 * <p>扣减与返还口径均为上链次数: BLOCK_CHAIN 钱包科目按 1 分槽位 = 1 次存储, 次数由
 * 上链次数套餐充值而来</p>
 */
public interface ChainAccountApi {

    /**
     * 预扣链账户上链次数 (结果三分: SUCCESS 动账生效 / INSUFFICIENT 明确未扣到 / UNKNOWN 结果未知需对账,
     * UNKNOWN 语义由调用方决定且禁止换号重试, 见 {@link DeductResult})
     *
     * @param accountId   账号ID
     * @param accountType 客户类型 (链账户口径)
     * @param count       扣减次数
     * @param bizNo       业务单号 (财务域按单号查重)
     * @param remark      流水备注
     * @return 扣减结果
     */
    DeductResult deductTimes(Long accountId, Integer accountType, Integer count, String bizNo, String remark);

    /**
     * 返还预扣的链账户上链次数 (上链失败回补; 返还失败不抛错只记日志, 由对账兜底)
     *
     * @param accountId   账号ID
     * @param accountType 客户类型 (链账户口径)
     * @param count       返还次数 (取扣次时快照)
     * @param bizNo       业务单号
     * @param remark      流水备注
     */
    void refundTimes(Long accountId, Integer accountType, Integer count, String bizNo, String remark);
}
