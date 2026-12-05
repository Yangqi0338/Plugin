package com.newzkl.platform.plugin.appmarket.domain.service.impl;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.newzkl.platform.base.common.core.model.exception.BaseErrorCode;
import com.newzkl.platform.base.common.core.model.exception.ThrowsException;
import com.newzkl.platform.base.common.core.model.money.Money;
import com.newzkl.platform.plugin.appmarket.domain.adapt.api.AppMarketAccountApi;
import com.newzkl.platform.plugin.appmarket.domain.adapt.api.AppMarketStoreApi;
import com.newzkl.platform.plugin.appmarket.domain.adapt.repository.AppMarketPerformanceRepository;
import com.newzkl.platform.plugin.appmarket.domain.service.AppMarketPerformanceDomain;
import com.newzkl.platform.plugin.appmarket.model.dto.AppMarketAppOrderDTO;
import com.newzkl.platform.plugin.appmarket.model.dto.AppMarketPerformanceDTO;
import com.newzkl.platform.plugin.appmarket.model.dto.AppMarketPerformanceSummaryDTO;
import com.newzkl.platform.plugin.appmarket.model.enums.AppMarketEnum;
import com.newzkl.platform.plugin.appmarket.model.query.AppMarketPerformanceAccountQuery;
import com.newzkl.platform.plugin.appmarket.model.query.AppMarketPerformanceSummaryQuery;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.dao.DuplicateKeyException;
import org.springframework.stereotype.Service;

import java.time.LocalDateTime;
import java.time.YearMonth;
import java.util.List;

/**
 * 应用市场业绩领域服务实现
 *
 * <p>资格在支付时点查询门店域并固化: 下单人为店主记个人业绩, 直接上级为店主记直推业绩;
 * 行存在即代表写入时点具备资格, 未来退款冲正以负数行叠加</p>
 *
 * @author noah
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class AppMarketPerformanceDomainImpl implements AppMarketPerformanceDomain {

    /**
     * 直接上级追溯深度
     */
    private static final int DIRECT_PARENT_DEPTH = 1;

    private final AppMarketPerformanceRepository appMarketPerformanceRepository;
    private final AppMarketStoreApi appMarketStoreApi;
    private final AppMarketAccountApi appMarketAccountApi;

    /**
     * 支付成功后写入应用订单的业绩记录
     *
     * @param appOrder 命中的应用订单, 可空
     */
    @Override
    public void recordPayment(AppMarketAppOrderDTO appOrder) {
        if (appOrder == null || appOrder.getAppType() != AppMarketEnum.AppType.STORE_COMMISSION_TEMPLATE) {
            return;
        }
        Money amount = appOrder.getGoodsAmount();
        if (Money.isNull(amount) || !amount.greaterThanZero()) {
            return;
        }
        Long buyerAccountId = appOrder.getAccountId();
        boolean buyerStoreOwner = appMarketStoreApi.storeExists(buyerAccountId);
        Long parentAccountId = directParent(buyerAccountId);
        boolean parentStoreOwner = parentAccountId != null && appMarketStoreApi.storeExists(parentAccountId);
        String eventId = String.valueOf(appOrder.getOrderId());
        int written = 0;
        if (buyerStoreOwner) {
            written += writeIfAbsent(appOrder, eventId, AppMarketEnum.PerformanceType.PERSONAL,
                    buyerAccountId, amount);
        }
        if (parentStoreOwner) {
            written += writeIfAbsent(appOrder, eventId, AppMarketEnum.PerformanceType.DIRECT,
                    parentAccountId, amount);
        }
        log.info("[appmarket][performance] 业绩账写入完成, orderId={}, appId={}, buyerStoreOwner={}, parentId={}, "
                        + "parentStoreOwner={}, written={}",
                appOrder.getOrderId(), appOrder.getAppId(), buyerStoreOwner, parentAccountId, parentStoreOwner, written);
    }

    /**
     * 账户业绩明细分页
     *
     * @param query 查询条件
     * @return 业绩明细分页
     */
    @Override
    public Page<AppMarketPerformanceDTO> pageAccount(AppMarketPerformanceAccountQuery query) {
        ThrowsException.isNull(query.getAccountId(), BaseErrorCode.PARAM, "账号不能为空");
        return appMarketPerformanceRepository.pageAccount(query);
    }

    /**
     * 全员业绩汇总分页
     *
     * @param query 查询条件
     * @return 归属人业绩汇总分页
     */
    @Override
    public Page<AppMarketPerformanceSummaryDTO> summaryPage(AppMarketPerformanceSummaryQuery query) {
        return appMarketPerformanceRepository.summaryPage(query);
    }

    /**
     * 查询账号的直接上级
     *
     * @param accountId 账号ID
     * @return 直接上级账号, 邀请链缺失返回 null
     */
    private Long directParent(Long accountId) {
        List<Long> chain = appMarketAccountApi.inviteChain(accountId, DIRECT_PARENT_DEPTH);
        return chain == null || chain.isEmpty() ? null : chain.get(0);
    }

    /**
     * 缺失时写入单行业绩记录
     *
     * @param appOrder 应用订单
     * @param eventId 业务事件号
     * @param perfType 业绩类型
     * @param benefitAccountId 业绩归属人
     * @param amount 业绩金额
     * @return 本次写入返回 1, 已存在或并发重复返回 0
     */
    private int writeIfAbsent(AppMarketAppOrderDTO appOrder, String eventId, AppMarketEnum.PerformanceType perfType,
                              Long benefitAccountId, Money amount) {
        AppMarketEnum.PerformanceSource source = AppMarketEnum.PerformanceSource.ORDER_PAYMENT;
        if (appMarketPerformanceRepository.exists(eventId, appOrder.getAppId(), perfType, benefitAccountId, source)) {
            return 0;
        }
        AppMarketPerformanceDTO performance = new AppMarketPerformanceDTO();
        performance.setOrderId(appOrder.getOrderId());
        performance.setOrderNo(appOrder.getOrderNo());
        performance.setAppId(appOrder.getAppId());
        performance.setAppType(appOrder.getAppType());
        performance.setEventId(eventId);
        performance.setSource(source);
        performance.setPerfType(perfType);
        performance.setBuyerAccountId(appOrder.getAccountId());
        performance.setBenefitAccountId(benefitAccountId);
        performance.setAmount(amount);
        performance.setPayTime(appOrder.getPayTime());
        performance.setBillMonth(YearMonth.from(appOrder.getPayTime()).toString());
        try {
            appMarketPerformanceRepository.save(performance);
            return 1;
        } catch (DuplicateKeyException e) {
            log.info("[appmarket][performance] 业绩账并发重复写入跳过, eventId={}, appId={}, perfType={}, "
                    + "benefitAccountId={}", eventId, appOrder.getAppId(), perfType, benefitAccountId);
            return 0;
        }
    }
}
