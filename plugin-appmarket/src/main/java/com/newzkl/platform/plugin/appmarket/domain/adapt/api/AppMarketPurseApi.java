package com.newzkl.platform.plugin.appmarket.domain.adapt.api;

import com.newzkl.platform.base.common.core.model.money.Money;
import com.newzkl.platform.base.common.ddd.model.enums.finance.PurseEnum;

/**
 * 钱包入账出站端口
 *
 * <p>奖励发放走 biz-finance 通用动账链路, 幂等由钱包侧按 bizNo + 动账类型兜底;
 * 受益人统一按会员身份入账</p>
 *
 * @author noah
 */
public interface AppMarketPurseApi {

    /**
     * 钱包收益入账
     *
     * @param bizNo 业务单号 (计划记录号, 幂等键)
     * @param accountId 受益账号ID
     * @param purseType 钱包科目
     * @param alterType 动账类型
     * @param amount 入账金额
     */
    void purseAdd(String bizNo, Long accountId, PurseEnum.Type purseType, PurseEnum.AlterType alterType, Money amount);
}
