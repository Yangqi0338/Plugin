package com.newzkl.platform.plugin.activity.domain.adapt.repository;

import com.newzkl.platform.plugin.activity.model.dto.CciCommissionEnteredSumDTO;
import com.newzkl.platform.plugin.activity.model.dto.CciCommissionRecordDTO;
import com.newzkl.platform.base.common.core.model.money.Money;
import com.newzkl.platform.base.common.ddd.model.enums.market.CciActivityEnum;

import java.util.List;

/**
 * CCI 分佣记录仓储
 *
 * @author noah
 */
public interface CciCommissionRecordRepository {

    /**
     * 批量新建分佣记录
     *
     * @param list 分佣记录列表 (orderNo/generation 必带, 唯一索引 orderNo+generation 防重)
     * @return 插入行数
     */
    int batchCreate(List<CciCommissionRecordDTO> list);

    /**
     * 查订单的分佣记录
     *
     * @param orderNo 订单编号
     * @return 分佣记录列表, 无则空列表
     */
    List<CciCommissionRecordDTO> listByOrderNo(String orderNo);

    /**
     * 更新分佣记录入账状态
     *
     * @param ids 分佣记录 ID 集
     * @param state 目标入账状态
     * @return 更新行数
     */
    int updateState(List<Long> ids, CciActivityEnum.CommissionState state);

    /**
     * 汇总待入账 (WAIT_ENTRY) 记录的余额奖励合计
     *
     * <p>钱包「待入账金额」余额科目口径: 待入账分佣的 balance_amount 合计;
     * accountId 为空时为全部用户的全平台汇总, 非空时为该受益人的个人汇总</p>
     *
     * @param accountId 受益账号ID, 空=全平台汇总
     * @return 余额奖励合计, 无行返回 0
     */
    Money sumPendingCommissionBalance(Long accountId);

    /**
     * 汇总待入账 (WAIT_ENTRY) 记录的 CCI 奖励合计
     *
     * <p>钱包「待入账金额」CCI 科目口径: 待入账分佣的 cci_amount 合计;
     * accountId 为空时为全部用户的全平台汇总, 非空时为该受益人的个人汇总</p>
     *
     * @param accountId 受益账号ID, 空=全平台汇总
     * @return CCI 奖励合计, 无行返回 0
     */
    Money sumPendingCommissionCci(Long accountId);

    /**
     * 按受益账号分组汇总已入账 (ENTERED) 记录的余额奖励合计
     *
     * <p>钱包「平台钱包用户列表」余额科目累计结算金额口径:
     * 已入账分佣按 benefit_account_id 分组的 balance_amount 合计</p>
     *
     * @param accountIds 受益账号ID集, 空集合返回空集
     * @return 分组汇总行 (accountId + 合计金额), 无已入账记录返回空集
     */
    List<CciCommissionEnteredSumDTO> listEnteredCommissionBalance(List<Long> accountIds);

    /**
     * 按受益账号分组汇总已入账 (ENTERED) 记录的 CCI 奖励合计
     *
     * <p>钱包「平台钱包用户列表」CCI 科目累计结算金额口径:
     * 已入账分佣按 benefit_account_id 分组的 cci_amount 合计</p>
     *
     * @param accountIds 受益账号ID集, 空集合返回空集
     * @return 分组汇总行 (accountId + 合计金额), 无已入账记录返回空集
     */
    List<CciCommissionEnteredSumDTO> listEnteredCommissionCci(List<Long> accountIds);
}
