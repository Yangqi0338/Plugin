package com.newzkl.platform.plugin.activity.domain.service;

import com.newzkl.platform.plugin.activity.model.dto.CciCommissionEnteredSumDTO;
import com.newzkl.platform.plugin.activity.model.dto.CciCommissionRecordDTO;
import com.newzkl.platform.base.common.core.model.money.Money;
import com.newzkl.platform.base.common.ddd.model.enums.finance.PurseEnum;
import com.newzkl.platform.base.common.ddd.model.enums.market.CciActivityEnum;

import java.util.List;

/**
 * CCI 分佣记录领域服务
 *
 * <p>分佣发放为多行原子写, 事务落本领域服务; 唯一索引 (订单 + 代际) 兜底幂等,
 * 重复发放整体回滚由调用方捕获主键冲突处理</p>
 *
 * @author noah
 */
public interface CciCommissionDomain {

    /**
     * 批量落分佣记录 (WAIT_ENTRY)
     *
     * @param records 分佣记录集
     * @return 插入行数
     */
    int saveRecords(List<CciCommissionRecordDTO> records);

    /**
     * 按订单号查分佣记录
     *
     * @param orderNo 订单号
     * @return 分佣记录集, 无记录返回空集
     */
    List<CciCommissionRecordDTO> listByOrderNo(String orderNo);

    /**
     * 分佣记录状态流转为已入账
     *
     * @param ids 分佣记录行 ID 集
     * @return 更新行数
     */
    int markEntered(List<Long> ids);

    /**
     * 分佣发放 (支付成功事件入口, 支付即挂账)
     *
     * <p>绑定关联/落记录/入账/状态流转整笔同一事务, 任一记录入账失败即抛出整体回滚
     * (全部成功才算成功), 由 MQ 重试补偿; 钱包入账按记录编号 bizNo 幂等, 重试不重复入账</p>
     *
     * @param orderId 订单主键 (支付成功事件携带)
     * @return 分佣记录数 (含历史已入账行), 跳过/无奖励返回 0
     */
    int grantCommissions(Long orderId);
    /**
     * 按结算节点触发分佣入账 (各节点 MQ 消费统一入口)
     *
     * <p>入账整笔同一事务, 任一记录入账失败即抛出整体回滚 (全部成功才算成功), 由 MQ 重试补偿</p>
     *
     * @param orderId 订单主键
     * @param node    本次到达的结算节点
     * @return 生效分佣记录数, 节点不匹配/跳过返回 0
     */
    int grantCommissionsForNode(Long orderId, CciActivityEnum.SettleNode node);

    /**
     * 汇总待入账 (WAIT_ENTRY) 分佣金额
     *
     * <p>钱包「待入账金额」口径: 余额科目 sum balance_amount, CCI 科目 sum cci_amount;
     * 仅开放余额与 CCI 两科目, 其余抛参数异常;
     * accountId 为空时为全部用户的全平台汇总, 非空时为该受益人的个人汇总</p>
     *
     * @param purseType 钱包科目 (BALANCE / CCI)
     * @param accountId 受益账号ID, 空=全平台汇总
     * @return 待入账金额合计, 无记录返回 0
     */
    Money sumPendingCommission(PurseEnum.Type purseType, Long accountId);

    /**
     * 按受益账号分组汇总已入账 (ENTERED) 分佣金额
     *
     * <p>钱包「平台钱包用户列表」累计结算金额口径: 余额科目 sum balance_amount,
     * CCI 科目 sum cci_amount, 均按 benefit_account_id 分组;
     * 仅开放余额与 CCI 两科目, 其余抛参数异常;
     * 无已入账记录的账号不在结果中, 调用方按缺省 0 处理</p>
     *
     * @param purseType 钱包科目 (BALANCE / CCI)
     * @param accountIds 受益账号ID集, 空集合返回空集
     * @return 分组汇总行 (accountId + 合计金额), 无已入账记录返回空集
     */
    List<CciCommissionEnteredSumDTO> listEnteredCommission(PurseEnum.Type purseType, List<Long> accountIds);
}
