package com.newzkl.platform.plugin.blockchain.model.enums;

/**
 * 链账户预扣次数结果
 *
 * <p>三分语义: 成功 / 明确未扣到 / 结果未知。结果未知(超时/异常)时是否已扣次数无法确定,
 * 调用方必须按"待对账"处理, 禁止换号新增扣次重试, 否则财务域按 bizNo 的查重幂等被绕开有双扣风险</p>
 */
public enum DeductResult {

    /**
     * 扣次成功 (动账已生效)
     */
    SUCCESS,

    /**
     * 明确未扣到 (余额不足/科目缺失/无法定位钱包身份, 财务域条件更新命中 0 行)
     */
    INSUFFICIENT,

    /**
     * 动账结果未知 (超时/网络/系统异常, 是否已扣次数待对账确认)
     */
    UNKNOWN
}
