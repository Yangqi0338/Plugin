package com.newzkl.platform.plugin.appmarket.domain.service.impl;

import cn.hutool.core.collection.CollUtil;
import com.newzkl.platform.base.common.core.model.money.Money;
import com.newzkl.platform.base.common.ddd.model.enums.market.FissionEnum;
import com.newzkl.platform.plugin.appmarket.domain.adapt.api.AppMarketAccountApi;
import com.newzkl.platform.plugin.appmarket.domain.adapt.api.AppMarketGoodsRegionApi;
import com.newzkl.platform.plugin.appmarket.domain.adapt.api.AppMarketStoreApi;
import com.newzkl.platform.plugin.appmarket.domain.adapt.repository.AppMarketAppOrderRepository;
import com.newzkl.platform.plugin.appmarket.domain.adapt.repository.AppMarketAppRepository;
import com.newzkl.platform.plugin.appmarket.domain.adapt.repository.AppMarketRewardPlanRepository;
import com.newzkl.platform.plugin.appmarket.domain.service.AppMarketRewardDomain;
import com.newzkl.platform.plugin.appmarket.model.dto.AppMarketAppDTO;
import com.newzkl.platform.plugin.appmarket.model.dto.AppMarketAppDetailConfig;
import com.newzkl.platform.plugin.appmarket.model.dto.AppMarketAppOrderDTO;
import com.newzkl.platform.plugin.appmarket.model.dto.AppMarketAppOrderItemDTO;
import com.newzkl.platform.plugin.appmarket.model.dto.AppMarketRewardPlanDTO;
import com.newzkl.platform.plugin.appmarket.model.dto.AppMarketRewardScopeConfig;
import com.newzkl.platform.plugin.appmarket.model.dto.AppMarketRoleReward;
import com.newzkl.platform.plugin.appmarket.model.dto.CciRewardInstallment;
import com.newzkl.platform.plugin.appmarket.model.enums.AppMarketEnum;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;

/**
 * 应用市场奖励结算领域服务实现
 *
 * <p>结算以应用订单为锚: 仅待结算且快照节点一致的应用订单可推进, 条件更新抢占后同事务生成计划;
 * 计划粒度订单 × 应用 × 作用域 × 角色 × 奖励类型 × 笔次, 规则快照固化后不再回读配置</p>
 *
 * @author noah
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class AppMarketRewardDomainImpl implements AppMarketRewardDomain {

    /**
     * 百分数基数
     */
    private static final BigDecimal PERCENT_BASE = new BigDecimal("100");

    /**
     * 金豆固定单笔比例
     */
    private static final BigDecimal FULL_RATIO = new BigDecimal("100");

    /**
     * 会员邀请链追溯深度 (1~4 代)
     */
    private static final int INVITE_DEPTH = 4;

    private final AppMarketAppRepository appMarketAppRepository;
    private final AppMarketAppOrderRepository appMarketAppOrderRepository;
    private final AppMarketRewardPlanRepository appMarketRewardPlanRepository;
    private final AppMarketAccountApi appMarketAccountApi;
    private final AppMarketStoreApi appMarketStoreApi;
    private final AppMarketGoodsRegionApi appMarketGoodsRegionApi;

    /**
     * 按结算节点结算订单下的应用订单
     *
     * @param orderId 订单主键
     * @param node 到达的结算节点
     * @param nodeTime 节点事件发生时间, 可空取当前时间
     * @return 本次生成的发放计划, 节点不一致/已结算/无配置返回空列表
     */
    @Override
    @Transactional(rollbackFor = Exception.class)
    public List<AppMarketRewardPlanDTO> settleByNode(Long orderId, AppMarketEnum.SettlementTime node,
                                                     LocalDateTime nodeTime) {
        LocalDateTime settleTime = nodeTime == null ? LocalDateTime.now() : nodeTime;
        List<AppMarketRewardPlanDTO> created = new ArrayList<>();
        List<AppMarketAppOrderDTO> pending = appMarketAppOrderRepository.listPendingByOrderId(orderId);
        if (pending.isEmpty()) {
            if (!appMarketAppOrderRepository.existsByOrderId(orderId)) {
                log.error("[appmarket][reward] 结算节点事件先于应用订单到达, 仅记录错误日志, orderId={}, node={}",
                        orderId, node);
            }
            return created;
        }
        for (AppMarketAppOrderDTO appOrder : pending) {
            if (appOrder.getSettlementTime() != node) {
                continue;
            }
            // 先条件抢占结算状态, 重复事件与并发消费只有一个能生成计划
            if (!appMarketAppOrderRepository.markSettled(appOrder.getId())) {
                continue;
            }
            List<AppMarketRewardPlanDTO> plans = buildPlans(appOrder, settleTime);
            if (!plans.isEmpty()) {
                appMarketRewardPlanRepository.saveBatch(plans);
            }
            created.addAll(plans);
        }
        return created;
    }

    /**
     * 生成应用订单的发放计划
     *
     * <p>一个订单只归属一个奖励作用域: 活动类为指定商品作用域, 模板类按商品区间归属;
     * 奖励基数直接取应用订单命中行货款合计, 不做按行拆分</p>
     *
     * @param appOrder 待结算应用订单
     * @param settleTime 结算时点
     * @return 发放计划, 配置缺失或无比例返回空列表
     */
    private List<AppMarketRewardPlanDTO> buildPlans(AppMarketAppOrderDTO appOrder, LocalDateTime settleTime) {
        AppMarketAppDTO app = appMarketAppRepository.get(appOrder.getAppId());
        AppMarketAppDetailConfig config = app == null ? null : app.getDetailConfig();
        if (config == null || CollUtil.isEmpty(config.getRewardScopes())) {
            log.error("[appmarket][reward] 应用分佣配置缺失, 零奖励推进结算, orderId={}, appId={}",
                    appOrder.getOrderId(), appOrder.getAppId());
            return List.of();
        }
        AppMarketEnum.RewardScopeType scopeType = resolveScopeType(appOrder);
        if (scopeType == null) {
            log.error("[appmarket][reward] 应用订单无命中行, 零奖励推进结算, orderId={}, appId={}",
                    appOrder.getOrderId(), appOrder.getAppId());
            return List.of();
        }
        AppMarketRewardScopeConfig scopeConfig = findScopeConfig(config.getRewardScopes(), scopeType);
        if (scopeConfig == null || CollUtil.isEmpty(scopeConfig.getRoleRewards())) {
            log.error("[appmarket][reward] 应用未配置订单所属作用域, 零奖励推进结算, orderId={}, appId={}, scope={}",
                    appOrder.getOrderId(), appOrder.getAppId(), scopeType);
            return List.of();
        }
        Money basis = appOrder.getGoodsAmount();
        if (!basis.greaterThanZero()) {
            return List.of();
        }
        Map<FissionEnum.Role, Long> beneficiaries = resolveBeneficiaries(appOrder, List.of(scopeConfig));
        List<AppMarketRewardPlanDTO> plans = new ArrayList<>();
        for (AppMarketRoleReward roleReward : scopeConfig.getRoleRewards()) {
            Long benefitAccountId = beneficiaries.get(roleReward.getRole());
            if (benefitAccountId == null) {
                continue;
            }
            addJindouPlan(plans, appOrder, scopeConfig, roleReward, basis, benefitAccountId, settleTime);
            addCciPlans(plans, appOrder, scopeConfig, roleReward, basis, benefitAccountId, settleTime);
        }
        return plans;
    }

    /**
     * 解析订单归属的奖励作用域
     *
     * <p>活动类固定为指定商品作用域; 模板类取订单任一行命中行的商品区间, 同一订单不会跨作用域</p>
     *
     * @param appOrder 应用订单
     * @return 作用域类型, 无命中行返回 null
     */
    private AppMarketEnum.RewardScopeType resolveScopeType(AppMarketAppOrderDTO appOrder) {
        if (appOrder.getAppType() != AppMarketEnum.AppType.STORE_COMMISSION_TEMPLATE) {
            return AppMarketEnum.RewardScopeType.GOODS;
        }
        AppMarketAppOrderItemDTO firstItem = CollUtil.getFirst(CollUtil.emptyIfNull(appOrder.getItemSnapshot()));
        return firstItem == null ? null : appMarketGoodsRegionApi.regionOf(firstItem.getStoreSpuId());
    }

    /**
     * 从应用配置中查找指定作用域
     *
     * @param scopes 作用域配置
     * @param scopeType 作用域类型
     * @return 命中的作用域配置, 未配置返回 null
     */
    private AppMarketRewardScopeConfig findScopeConfig(List<AppMarketRewardScopeConfig> scopes,
                                                       AppMarketEnum.RewardScopeType scopeType) {
        for (AppMarketRewardScopeConfig scope : scopes) {
            if (scope.getScopeType() == scopeType) {
                return scope;
            }
        }
        return null;
    }

    /**
     * 解析配置中全部角色的受益人
     *
     * @param appOrder 应用订单
     * @param scopes 作用域配置
     * @return 角色 → 受益人账号, 解析不到的角色不在结果中
     */
    private Map<FissionEnum.Role, Long> resolveBeneficiaries(AppMarketAppOrderDTO appOrder,
                                                            List<AppMarketRewardScopeConfig> scopes) {
        Map<FissionEnum.Role, Long> result = new EnumMap<>(FissionEnum.Role.class);
        List<Long> memberChain = null;
        Long storeOwnerId = null;
        boolean storeOwnerLoaded = false;
        Long storeOwnerParentId = null;
        boolean storeOwnerParentLoaded = false;
        for (AppMarketRewardScopeConfig scope : scopes) {
            for (AppMarketRoleReward roleReward : CollUtil.emptyIfNull(scope.getRoleRewards())) {
                FissionEnum.Role role = roleReward.getRole();
                if (role == null || result.containsKey(role)) {
                    continue;
                }
                Long beneficiary = null;
                if (role == FissionEnum.Role.ORDER_USER) {
                    beneficiary = appOrder.getAccountId();
                } else if (role.getCode() >= FissionEnum.Role.DIRECT_PARENT.getCode()
                        && role.getCode() <= FissionEnum.Role.GENERATION_FOURTH.getCode()) {
                    if (memberChain == null) {
                        memberChain = appMarketAccountApi.inviteChain(appOrder.getAccountId(), INVITE_DEPTH);
                    }
                    int index = role.getCode() - 1;
                    beneficiary = index < memberChain.size() ? memberChain.get(index) : null;
                } else if (role == FissionEnum.Role.STORE_OWNER) {
                    if (!storeOwnerLoaded) {
                        storeOwnerId = appMarketStoreApi.storeOwnerId(appOrder.getStoreId());
                        storeOwnerLoaded = true;
                    }
                    beneficiary = storeOwnerId;
                } else if (role == FissionEnum.Role.STORE_OWNER_PARENT) {
                    if (!storeOwnerLoaded) {
                        storeOwnerId = appMarketStoreApi.storeOwnerId(appOrder.getStoreId());
                        storeOwnerLoaded = true;
                    }
                    if (!storeOwnerParentLoaded) {
                        storeOwnerParentId = resolveStoreOwnerParent(storeOwnerId);
                        storeOwnerParentLoaded = true;
                    }
                    beneficiary = storeOwnerParentId;
                }
                if (beneficiary == null) {
                    log.info("[appmarket][reward] 角色受益人解析不到, 跳过该角色, orderId={}, appId={}, role={}",
                            appOrder.getOrderId(), appOrder.getAppId(), role);
                    continue;
                }
                result.put(role, beneficiary);
            }
        }
        return result;
    }

    /**
     * 解析店主的直接上级: 店主邀请链第 1 代且须自身为店主
     *
     * @param storeOwnerId 店主账号, 可空
     * @return 上级账号, 上级非店主或链路缺失返回 null
     */
    private Long resolveStoreOwnerParent(Long storeOwnerId) {
        if (storeOwnerId == null) {
            return null;
        }
        List<Long> chain = appMarketAccountApi.inviteChain(storeOwnerId, 1);
        if (CollUtil.isEmpty(chain)) {
            return null;
        }
        Long parentId = chain.get(0);
        return appMarketStoreApi.storeExists(parentId) ? parentId : null;
    }

    /**
     * 追加金豆计划 (单笔 100%)
     */
    private void addJindouPlan(List<AppMarketRewardPlanDTO> plans, AppMarketAppOrderDTO appOrder,
                               AppMarketRewardScopeConfig scopeConfig, AppMarketRoleReward roleReward,
                               Money basis, Long benefitAccountId, LocalDateTime settleTime) {
        BigDecimal ratio = roleReward.getJindouRatio();
        if (ratio == null || ratio.signum() <= 0) {
            return;
        }
        long cents = percentCents(basis.getCent(), ratio);
        if (cents <= 0) {
            return;
        }
        AppMarketRewardPlanDTO plan = basePlan(appOrder, scopeConfig, roleReward, AppMarketEnum.RewardKind.JINDOU,
                benefitAccountId, basis, Money.of(cents), 1);
        plan.setInstallmentAmount(Money.of(cents));
        plan.setInstallmentRatio(FULL_RATIO);
        plan.setDueTime(settleTime);
        plans.add(plan);
    }

    /**
     * 追加 CCI 计划 (按规则快照拆笔, 末笔吃差额)
     */
    private void addCciPlans(List<AppMarketRewardPlanDTO> plans, AppMarketAppOrderDTO appOrder,
                             AppMarketRewardScopeConfig scopeConfig, AppMarketRoleReward roleReward,
                             Money basis, Long benefitAccountId, LocalDateTime settleTime) {
        BigDecimal ratio = roleReward.getCciRatio();
        if (ratio == null || ratio.signum() <= 0) {
            return;
        }
        long totalCents = percentCents(basis.getCent(), ratio);
        if (totalCents <= 0) {
            return;
        }
        List<CciRewardInstallment> rules = resolveInstallments(scopeConfig);
        if (rules.isEmpty()) {
            log.error("[appmarket][reward] CCI 规则快照缺失, 跳过该角色 CCI 奖励, orderId={}, appId={}, role={}",
                    appOrder.getOrderId(), appOrder.getAppId(), roleReward.getRole());
            return;
        }
        long allocated = 0;
        for (int index = 0; index < rules.size(); index++) {
            CciRewardInstallment rule = rules.get(index);
            long cents = index == rules.size() - 1
                    ? totalCents - allocated
                    : percentCents(totalCents, rule.getRatio());
            allocated += cents;
            if (cents <= 0) {
                continue;
            }
            AppMarketRewardPlanDTO plan = basePlan(appOrder, scopeConfig, roleReward, AppMarketEnum.RewardKind.CCI,
                    benefitAccountId, basis, Money.of(totalCents), rule.getSeq());
            plan.setInstallmentAmount(Money.of(cents));
            plan.setInstallmentRatio(rule.getRatio());
            if (index == 0) {
                plan.setDueTime(settleTime);
            }
            plans.add(plan);
        }
    }

    /**
     * 组装计划公共字段
     */
    private AppMarketRewardPlanDTO basePlan(AppMarketAppOrderDTO appOrder, AppMarketRewardScopeConfig scopeConfig,
                                            AppMarketRoleReward roleReward, AppMarketEnum.RewardKind rewardKind,
                                            Long benefitAccountId, Money basis, Money totalAmount, Integer seq) {
        AppMarketRewardPlanDTO plan = new AppMarketRewardPlanDTO();
        plan.setOrderId(appOrder.getOrderId());
        plan.setOrderNo(appOrder.getOrderNo());
        plan.setAppId(appOrder.getAppId());
        plan.setScopeType(scopeConfig.getScopeType());
        plan.setRole(roleReward.getRole());
        plan.setRewardKind(rewardKind);
        plan.setSeq(seq);
        plan.setBaseAmount(basis);
        plan.setTotalAmount(totalAmount);
        plan.setBenefitAccountId(benefitAccountId);
        plan.setRecordNo(buildRecordNo(appOrder, scopeConfig.getScopeType(), roleReward.getRole(), rewardKind, seq));
        plan.setStatus(AppMarketEnum.PlanStatus.PENDING_ISSUE);
        plan.setRuleSnapshot(scopeConfig.getRewardRule() == null ? null : scopeConfig.getRewardRule().getSnapshot());
        return plan;
    }

    /**
     * 生成计划记录号 (计划唯一, 兼作换算与钱包入账业务单号)
     */
    private String buildRecordNo(AppMarketAppOrderDTO appOrder, AppMarketEnum.RewardScopeType scopeType,
                                 FissionEnum.Role role, AppMarketEnum.RewardKind rewardKind, Integer seq) {
        return "AMR" + appOrder.getOrderId() + "-" + appOrder.getAppId() + "-" + scopeType.getCode()
                + "-" + role.getCode() + "-" + rewardKind.getCode() + "-" + seq;
    }

    /**
     * 解析按笔次升序的 CCI 规则
     */
    private List<CciRewardInstallment> resolveInstallments(AppMarketRewardScopeConfig scopeConfig) {
        if (scopeConfig.getRewardRule() == null || scopeConfig.getRewardRule().getSnapshot() == null
                || CollUtil.isEmpty(scopeConfig.getRewardRule().getSnapshot().getCciRules())) {
            return List.of();
        }
        return scopeConfig.getRewardRule().getSnapshot().getCciRules().stream()
                .filter(rule -> rule.getSeq() != null && rule.getRatio() != null)
                .sorted(Comparator.comparing(CciRewardInstallment::getSeq))
                .toList();
    }

    /**
     * 按比例取整到分 (向下取整)
     */
    private long percentCents(long baseCents, BigDecimal ratio) {
        return BigDecimal.valueOf(baseCents)
                .multiply(ratio)
                .divide(PERCENT_BASE, 0, RoundingMode.FLOOR)
                .longValueExact();
    }
}
