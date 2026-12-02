package com.newzkl.platform.plugin.activity.domain.service.impl;

import cn.hutool.core.collection.CollUtil;
import cn.hutool.core.util.NumberUtil;
import com.newzkl.platform.base.biz.market.domain.adapt.api.AccountApi;
import com.newzkl.platform.base.biz.order.model.enums.OrderTypeEnum;
import com.newzkl.platform.plugin.activity.domain.adapt.api.OrderApi;
import com.newzkl.platform.base.biz.market.domain.adapt.api.PurseApi;
import com.newzkl.platform.plugin.activity.domain.adapt.repository.CciCommissionRecordRepository;
import com.newzkl.platform.plugin.activity.domain.service.CciActivityDomain;
import com.newzkl.platform.plugin.activity.domain.service.CciActivityMonthBillDomain;
import com.newzkl.platform.plugin.activity.domain.service.CciActivityOrderRelationDomain;
import com.newzkl.platform.plugin.activity.domain.service.CciCommissionDomain;
import com.newzkl.platform.plugin.activity.model.dto.CciActivityAggregateDTO;
import com.newzkl.platform.plugin.activity.model.dto.CciActivityAwardDTO;
import com.newzkl.platform.plugin.activity.model.dto.CciCommissionEnteredSumDTO;
import com.newzkl.platform.plugin.activity.model.dto.CciCommissionOrderDTO;
import com.newzkl.platform.plugin.activity.model.dto.CciCommissionRecordDTO;
import com.newzkl.platform.plugin.activity.model.dto.CciActivityOrderRelationDTO;
import com.newzkl.platform.base.common.core.model.exception.BaseErrorCode;
import com.newzkl.platform.base.common.core.model.exception.ThrowsException;
import com.newzkl.platform.base.common.core.model.money.Money;
import com.newzkl.platform.base.common.ddd.model.enums.finance.PurseEnum;
import com.newzkl.platform.base.common.ddd.model.enums.market.CciActivityEnum;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Map;
import java.util.function.Function;
import java.util.stream.Collectors;

/**
 * CCI 分佣记录领域服务实现
 *
 * <p>发放编排: 支付完成预建记录挂账 (事务, WAIT_ENTRY) → 快照节点对应事件到达后逐条入账
 * (钱包幂等) → 置已入账 (事务) → 回填活动订单关联表分佣总额; 入账不在建记录事务内, 失败留 WAIT_ENTRY
 * 由下次消费补偿</p>
 *
 * @author noah
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class CciCommissionDomainImpl implements CciCommissionDomain {

    /**
     * 追代上限 (决策 D2: 团队奖最多 4 代)
     */
    static final int MAX_GENERATION = 4;

    private final CciCommissionRecordRepository cciCommissionRecordRepository;
    private final CciActivityDomain cciActivityDomain;
    private final CciActivityOrderRelationDomain cciActivityOrderRelationDomain;
    private final CciActivityMonthBillDomain cciActivityMonthBillDomain;
    private final OrderApi orderApi;
    private final AccountApi accountApi;
    private final PurseApi purseApi;

    @Override
    @Transactional(rollbackFor = Exception.class)
    public int saveRecords(List<CciCommissionRecordDTO> records) {
        if (records == null || records.isEmpty()) {
            return 0;
        }
        records.forEach(record -> record.setState(CciActivityEnum.CommissionState.WAIT_ENTRY));
        return cciCommissionRecordRepository.batchCreate(records);
    }

    @Override
    public List<CciCommissionRecordDTO> listByOrderNo(String orderNo) {
        return cciCommissionRecordRepository.listByOrderNo(orderNo);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public int markEntered(List<Long> ids) {
        if (ids == null || ids.isEmpty()) {
            return 0;
        }
        return cciCommissionRecordRepository.updateState(ids, CciActivityEnum.CommissionState.ENTERED);
    }

    @Override
    public int grantCommissions(Long orderId) {
        CciCommissionOrderDTO order = orderApi.commissionBase(orderId);
        if (order == null) {
            log.warn("CCI分佣跳过: 订单不存在, orderId={}", orderId);
            return 0;
        }
        // 支付成功事件绑定活动订单关联 (唯一触发路径: Base 组合支付/三方回调均经 GOODS_ORDER_PAY_SUCCESS 到此);
        // 快照现查活动配置, 普通单零影响, 幂等由 bind 非空补写保证 (重复事件不覆盖已落值)
        bindOrderActivity(order);
        List<CciCommissionRecordDTO> records = ensureRecords(order);
        if (records.isEmpty()) {
            return 0;
        }
        // 快照节点为 PAY_FINISH (存量空值兜底) 的订单支付事件当场入账, 其余节点配置留待对应节点事件续发
        CciActivityEnum.SettleNode snapshotNode = order.getSettleNode() == null
                ? CciActivityEnum.SettleNode.PAY_FINISH : order.getSettleNode();
        if (snapshotNode == CciActivityEnum.SettleNode.PAY_FINISH) {
            creditRecords(order, records);
        }
        return records.size();
    }

    @Override
    public int grantCommissionsForNode(Long orderId, CciActivityEnum.SettleNode node) {
        if (orderId == null || node == null) {
            log.warn("CCI分佣跳过: 结算节点事件缺少订单ID或节点, orderId={}, node={}", orderId, node);
            return 0;
        }
        CciCommissionOrderDTO order = orderApi.commissionBase(orderId);
        if (order == null) {
            log.warn("CCI分佣跳过: 订单不存在, orderId={}, node={}", orderId, node);
            return 0;
        }
        // 快照节点为空 (存量单) 按 PAY_FINISH 兜底 (决策 D8)
        CciActivityEnum.SettleNode snapshotNode = order.getSettleNode() == null
                ? CciActivityEnum.SettleNode.PAY_FINISH : order.getSettleNode();
        if (snapshotNode != node) {
            log.info("CCI分佣跳过: 快照结算节点({})与到达节点({})不一致, orderId={}",
                    snapshotNode, node, orderId);
            return 0;
        }
        List<CciCommissionRecordDTO> records = ensureRecords(order);
        if (records.isEmpty()) {
            return 0;
        }
        creditRecords(order, records);
        return records.size();
    }

    /**
     * 支付成功事件绑定活动订单关联
     *
     * <p>快照现查活动配置 (结算节点/售后限制, 支付时现状落库) 并落支付快照 (下单人/组合支付总额/余额/CCI 实付);
     * 活动已删 (聚合缺失) 绑空快照行仅落订单关联与支付快照;
     * 幂等由 {@link CciActivityOrderRelationDomain#bind} 非空补写保证, 重复事件不覆盖已落值</p>
     *
     * @param order 分佣基础信息 (携订单ID与活动ID)
     */
    private void bindOrderActivity(CciCommissionOrderDTO order) {
        // 活动订单判定读 ext_column1 订单类别 (2=CCI活动单, 字典权威 OrderTypeEnum); 活动ID在 ext_column2
        if (!OrderTypeEnum.ACTIVITY.getCode().equals(order.getExtColumn1()) || order.getActivityId() == null) {
            return;
        }
        CciActivityAggregateDTO aggregate = cciActivityDomain.detailAggregate(order.getActivityId());
        CciActivityOrderRelationDTO dto = new CciActivityOrderRelationDTO();
        dto.setOrderId(order.getOrderId());
        dto.setActivityId(order.getActivityId());
        // 下单人与支付口径金额快照落关联表 (真源在订单表, 追溯/查询用)
        dto.setOrderNo(order.getOrderNo());
        dto.setReporterAccountId(order.getReporterAccountId());
        dto.setPayAmount(order.getPayAmount());
        dto.setBalancePayAmount(order.getBalancePayAmount());
        dto.setCciPayAmount(order.getCciPayAmount());
        dto.setGoodsAmount(order.getGoodsAmount());
        dto.setSpuId(order.getSpuId());
        if (aggregate != null && aggregate.getActivity() != null) {
            // 活动编号冗余落关联表 (原订单 activity_no 列迁出, Base 建单链不再落)
            dto.setActivityNo(aggregate.getActivity().getActivityNo());
            dto.setSettleNode(aggregate.getActivity().getSettleNode());
            dto.setRefundLimitList(aggregate.getActivity().getRefundFlags() == null
                    ? null : aggregate.getActivity().getRefundFlags().toFlagList());
        }
        // 月账单实时累加仅在首建事件触发 (重复事件 bind 补写返回 false, 增量累加天然防重)
        if (cciActivityOrderRelationDomain.bind(dto)) {
            accumulateMonthBill(dto);
        }
    }

    /**
     * 支付绑定后累加当月账单
     *
     * <p>附属动作: 账单增量累加失败仅记 ERROR 不阻断分佣主链路, 失败周期由月度任务
     * 重算回填统一纠正</p>
     *
     * @param relation 落库后的订单关联数据 (携订单ID/下单人/SPU/商品金额快照)
     */
    private void accumulateMonthBill(CciActivityOrderRelationDTO relation) {
        try {
            cciActivityMonthBillDomain.accumulateOnBind(relation, LocalDateTime.now());
        } catch (Exception e) {
            log.error("CCI月账单实时累加失败, 不阻断分佣主链路, 留待月度任务重算纠正", e);
        }
    }

    /**
     * 幂等确保分佣记录已落库
     *
     * <p>记录已存在 (支付事件首建成功入账中断的重试) 直接续用, 缺失时兜底补建
     * (存量单或支付事件建记录失败的场景)</p>
     *
     * @param order 分佣基础信息
     * @return 落库后的记录集 (带主键/记录编号), 无可发记录返回空集
     */
    private List<CciCommissionRecordDTO> ensureRecords(CciCommissionOrderDTO order) {
        List<CciCommissionRecordDTO> records = listByOrderNo(order.getOrderNo());
        if (records.isEmpty()) {
            records = buildAndSaveRecords(order);
        }
        return records;
    }

    /**
     * 待入账记录逐条入账并置已入账, 回填订单分佣总额
     *
     * <p>入账不在建记录事务内, 钱包按记录编号 bizNo 幂等; 单条入账失败留 WAIT_ENTRY
     * 记 ERROR, 下次节点事件补偿续发; 已入账行跳过</p>
     *
     * @param order   分佣基础信息
     * @param records 待处理的分佣记录集
     */
    private void creditRecords(CciCommissionOrderDTO order, List<CciCommissionRecordDTO> records) {
        // 幂等二层: 入账按记录编号 bizNo 幂等, 成功才置已入账; 失败留 WAIT_ENTRY 下轮补偿
        List<Long> enteredIds = new ArrayList<>();
        for (CciCommissionRecordDTO record : records) {
            if (record.getState() == CciActivityEnum.CommissionState.ENTERED) {
                continue;
            }
            try {
                creditRecord(record);
                enteredIds.add(record.getId());
            } catch (Exception e) {
                log.error("CCI分佣入账失败, 留待下次消费补偿: orderNo={}, recordNo={}, generation={}",
                        order.getOrderNo(), record.getRecordNo(), record.getGeneration(), e);
            }
        }
        markEntered(enteredIds);
        fillCommissionTotal(order);
    }

    /**
     * 计算并落分佣记录
     *
     * <p>普通单 (activityId 空) 或活动聚合缺失静默跳过; 金额全 0 的代际不落记录</p>
     *
     * @param order 分佣基础信息
     * @return 落库后的记录集 (带主键/记录编号), 无可发记录返回空集
     */
    private List<CciCommissionRecordDTO> buildAndSaveRecords(CciCommissionOrderDTO order) {
        Long activityId = order.getActivityId();
        if (activityId == null || order.getReporterAccountId() == null) {
            // 普通单 (无活动) ACK 跳过, 分佣零影响
            return List.of();
        }
        CciActivityAggregateDTO aggregate = cciActivityDomain.detailAggregate(activityId);
        if (aggregate == null || CollUtil.isEmpty(aggregate.getAwards())) {
            log.warn("CCI分佣跳过: 活动聚合或奖励配置缺失, orderNo={}, activityId={}", order.getOrderNo(), activityId);
            return List.of();
        }
        Map<Integer, CciActivityAwardDTO> awardMap = aggregate.getAwards().stream()
                .collect(Collectors.toMap(CciActivityAwardDTO::getGeneration, Function.identity(), (a, b) -> a));
        Money payAmount = Money.isNull(order.getPayAmount()) ? Money.ZERO : order.getPayAmount();
        // generation 0 = 报单人本人, 1-4 = 邀请树祖先链深度升序 (1=直接邀请人, 链不足缺几代跳几代)
        List<Long> ancestors = accountApi.ancestorChain(order.getReporterAccountId(), MAX_GENERATION);
        List<CciCommissionRecordDTO> records = new ArrayList<>();
        for (int generation = 0; generation <= MAX_GENERATION; generation++) {
            Long benefitAccountId = generation == 0 ? order.getReporterAccountId()
                    : CollUtil.get(ancestors, generation - 1);
            if (benefitAccountId == null) {
                continue;
            }
            CciActivityAwardDTO award = awardMap.get(generation);
            if (award == null) {
                continue;
            }
            CciActivityEnum.AwardUnit commissionUnit = resolveUnit(award.getCommissionUnit(), CciActivityEnum.AwardUnit.PERCENT);
            CciActivityEnum.AwardUnit cciUnit = resolveUnit(award.getCciUnit(), CciActivityEnum.AwardUnit.FIXED);
            Money balanceAmount = balanceReward(award, payAmount, commissionUnit);
            Money cciAmount = cciReward(award, payAmount, cciUnit);
            if (!balanceAmount.greaterThan(Money.ZERO) && !cciAmount.greaterThan(Money.ZERO)) {
                continue;
            }
            CciCommissionRecordDTO record = new CciCommissionRecordDTO();
            record.setOrderId(order.getOrderId());
            record.setOrderNo(order.getOrderNo());
            record.setActivityId(activityId);
            record.setBenefitAccountId(benefitAccountId);
            record.setReporterAccountId(order.getReporterAccountId());
            record.setGeneration(generation);
            record.setAwardName(award.getAwardName());
            record.setCommissionRate(award.getCommissionRate());
            record.setCommissionUnit(commissionUnit);
            record.setBalanceAmount(balanceAmount);
            record.setCciAmount(cciAmount);
            record.setCciUnit(cciUnit);
            records.add(record);
        }
        if (records.isEmpty()) {
            return List.of();
        }
        saveRecords(records);
        return listByOrderNo(order.getOrderNo());
    }

    /**
     * 余额奖励折算 (按佣金单位)
     *
     * <p>PERCENT = 订单实付 × 值 / 100, FIXED = 配置金额直接作为奖励, 值缺省记零</p>
     *
     * @param award 单代际奖励配置
     * @param payAmount 订单实付
     * @param unit 佣金奖励单位 (已解析有效值)
     * @return 余额奖励金额
     */
    private Money balanceReward(CciActivityAwardDTO award, Money payAmount, CciActivityEnum.AwardUnit unit) {
        if (unit == CciActivityEnum.AwardUnit.FIXED) {
            return award.getCommissionRate() == null ? Money.ZERO : Money.of(award.getCommissionRate());
        }
        return award.getCommissionRate() == null
                ? Money.ZERO : payAmount.percent(award.getCommissionRate().doubleValue());
    }

    /**
     * CCI 奖励折算 (按 CCI 单位)
     *
     * <p>FIXED = 配置值直接作为奖励个数 (与现金 1:1 计价), PERCENT = 订单实付 × 值 / 100
     * 作为 CCI 个数, 值缺省记零</p>
     *
     * @param award 单代际奖励配置
     * @param payAmount 订单实付
     * @param unit CCI 奖励单位 (已解析有效值)
     * @return CCI 奖励个数
     */
    private Money cciReward(CciActivityAwardDTO award, Money payAmount, CciActivityEnum.AwardUnit unit) {
        if (unit == CciActivityEnum.AwardUnit.PERCENT) {
            return award.getCciRate() == null
                    ? Money.ZERO : payAmount.percent(award.getCciRate().doubleValue());
        }
        return Money.isNull(award.getCciAmount()) ? Money.ZERO : award.getCciAmount();
    }

    /**
     * 解析有效奖励单位 (存量数据缺省兜底)
     *
     * @param unit 配置单位, 可空
     * @param defaultUnit 缺省单位
     * @return 有效单位
     */
    private CciActivityEnum.AwardUnit resolveUnit(CciActivityEnum.AwardUnit unit, CciActivityEnum.AwardUnit defaultUnit) {
        return unit == null ? defaultUnit : unit;
    }

    /**
     * 单条分佣入账 (钱包侧按 bizNo=记录编号 幂等)
     *
     * @param record 分佣记录
     */
    private void creditRecord(CciCommissionRecordDTO record) {
        if (record.getBalanceAmount() != null && record.getBalanceAmount().greaterThan(Money.ZERO)) {
            purseApi.purseAdd(record.getRecordNo(), record.getBenefitAccountId(),
                    PurseEnum.Type.BALANCE, PurseEnum.AlterType.COMMISSION, record.getBalanceAmount());
        }
        if (record.getCciAmount() != null && record.getCciAmount().greaterThan(Money.ZERO)) {
            purseApi.purseAdd(record.getRecordNo(), record.getBenefitAccountId(),
                    PurseEnum.Type.CCI, PurseEnum.AlterType.COMMISSION, record.getCciAmount());
        }
    }

    /**
     * 回填订单分佣总额至活动订单关联表 (已入账口径, 幂等覆盖; 未入账部分下轮消费重算)
     *
     * @param order 分佣基础信息 (携订单ID与单号)
     */
    private void fillCommissionTotal(CciCommissionOrderDTO order) {
        List<CciCommissionRecordDTO> records = listByOrderNo(order.getOrderNo());
        if (records.isEmpty()) {
            return;
        }
        List<Money> balances = records.stream()
                .filter(r -> r.getState() == CciActivityEnum.CommissionState.ENTERED
                        && r.getBalanceAmount() != null && r.getBalanceAmount().greaterThan(Money.ZERO))
                .map(CciCommissionRecordDTO::getBalanceAmount)
                .collect(Collectors.toList());
        List<Money> ccis = records.stream()
                .filter(r -> r.getState() == CciActivityEnum.CommissionState.ENTERED
                        && r.getCciAmount() != null && r.getCciAmount().greaterThan(Money.ZERO))
                .map(CciCommissionRecordDTO::getCciAmount)
                .collect(Collectors.toList());
        cciActivityOrderRelationDomain.updateCommissionTotal(order.getOrderId(),
                balances.isEmpty() ? Money.ZERO : Money.sum(balances),
                ccis.isEmpty() ? Money.ZERO : Money.sum(ccis));
    }

    /**
     * 解析祖先链为追代受益人序列
     *
     * <p>pidList 格式 '0,根id,父id,' 尾带逗号、不含自身; 根哨兵 0 剔除;
     * 链尾 4 段倒序排列: 结果第 N-1 项 = 第 N 代 (第 0 项=直接上级=一代);
     * 容忍历史脏数据 'null' 段, 非数字段跳过</p>
     *
     * @param pidList 祖先链串, 可空
     * @return 追代受益人账号序列 (一代起), 空链返回空集
     */
    static List<Long> parseAncestorIds(String pidList) {
        if (pidList == null || pidList.isBlank()) {
            return List.of();
        }
        List<Long> ids = new ArrayList<>();
        for (String segment : pidList.split(",")) {
            String trimmed = segment.trim();
            if (trimmed.isEmpty() || "0".equals(trimmed) || !NumberUtil.isLong(trimmed)) {
                continue;
            }
            ids.add(Long.parseLong(trimmed));
        }
        int from = Math.max(0, ids.size() - MAX_GENERATION);
        List<Long> tail = new ArrayList<>(ids.subList(from, ids.size()));
        Collections.reverse(tail);
        return tail;
    }

    @Override
    public Money sumPendingCommission(PurseEnum.Type purseType, Long accountId) {
        ThrowsException.isTrue(purseType != PurseEnum.Type.BALANCE && purseType != PurseEnum.Type.CCI,
                BaseErrorCode.PARAM, "钱包待入账汇总仅支持余额与CCI科目");
        return purseType == PurseEnum.Type.BALANCE
                ? cciCommissionRecordRepository.sumPendingCommissionBalance(accountId)
                : cciCommissionRecordRepository.sumPendingCommissionCci(accountId);
    }

    @Override
    public List<CciCommissionEnteredSumDTO> listEnteredCommission(PurseEnum.Type purseType, List<Long> accountIds) {
        ThrowsException.isTrue(purseType != PurseEnum.Type.BALANCE && purseType != PurseEnum.Type.CCI,
                BaseErrorCode.PARAM, "钱包分佣分组汇总仅支持余额与CCI科目");
        if (accountIds == null || accountIds.isEmpty()) {
            return List.of();
        }
        return purseType == PurseEnum.Type.BALANCE
                ? cciCommissionRecordRepository.listEnteredCommissionBalance(accountIds)
                : cciCommissionRecordRepository.listEnteredCommissionCci(accountIds);
    }
}
