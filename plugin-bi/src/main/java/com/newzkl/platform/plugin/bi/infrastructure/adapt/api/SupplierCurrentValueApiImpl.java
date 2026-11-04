package com.newzkl.platform.plugin.bi.infrastructure.adapt.api;

import com.newzkl.platform.base.biz.goods.domain.spu.repository.SpuRepository;
import com.newzkl.platform.base.biz.goods.facade.ISpuFacade;
import com.newzkl.platform.base.biz.goods.facade.model.SpuRpcQuery;
import com.newzkl.platform.base.biz.goods.model.goods.query.SpuQuery;
import com.newzkl.platform.base.biz.market.domain.adapt.repository.GoodsRelationRepository;
import com.newzkl.platform.base.biz.market.model.dto.relation.GoodsRelationQuery;
import com.newzkl.platform.base.biz.market.model.dto.relation.MarketGoodsRelationDTO;
import com.newzkl.platform.base.biz.order.domain.adapt.repository.OrderRepository;
import com.newzkl.platform.base.biz.order.domain.adapt.repository.RefundRepository;
import com.newzkl.platform.base.biz.order.model.req.query.OrderQuery;
import com.newzkl.platform.base.biz.order.model.req.query.RefundQuery;
import com.newzkl.platform.base.biz.store.domain.adapt.repository.StoreGoodsRepository;
import com.newzkl.platform.base.biz.store.model.query.StoreGoodsQuery;
import com.newzkl.platform.base.common.core.model.money.Money;
import com.newzkl.platform.base.common.ddd.facade.AccountPurseRpcQuery;
import com.newzkl.platform.base.common.ddd.infrastructure.rpc.RpcReference;
import com.newzkl.platform.base.common.ddd.model.enums.account.AccountEnum;
import com.newzkl.platform.base.common.ddd.model.enums.audit.AuditEnum;
import com.newzkl.platform.base.common.ddd.model.enums.finance.PurseEnum;
import com.newzkl.platform.base.common.ddd.model.enums.goods.GoodsRelationEnum;
import com.newzkl.platform.base.common.ddd.model.enums.order.OrderEnum;
import com.newzkl.platform.base.common.ddd.model.enums.order.RefundEnum;
import com.newzkl.platform.base.biz.finance.facade.PurseFacade;
import com.newzkl.platform.base.biz.finance.facade.model.PurseBalanceRpcVO;
import com.newzkl.platform.plugin.bi.domain.adapt.api.SupplierCurrentValueApi;
import com.newzkl.platform.plugin.bi.model.dto.SupplierCurrentValueInfo;
import com.newzkl.platform.plugin.bi.model.dto.SupplierTodoCountInfo;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;

import java.util.HashSet;
import java.util.List;
import java.util.Set;

/**
 * 供应商当前值出站端口实现
 *
 * <p>直查订单/售后/商品/铺货/钱包事实表, 不做 ±1 事件维护</p>
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class SupplierCurrentValueApiImpl implements SupplierCurrentValueApi {

    private final OrderRepository orderRepository;

    private final RefundRepository refundRepository;

    private final SpuRepository spuRepository;

    private final GoodsRelationRepository goodsRelationRepository;

    private final StoreGoodsRepository storeGoodsRepository;

    @RpcReference
    private ISpuFacade spuFacade;

    @RpcReference
    private PurseFacade purseFacade;

    @Override
    public SupplierTodoCountInfo todo(Long supplierId) {
        SupplierTodoCountInfo info = new SupplierTodoCountInfo();
        if (supplierId == null) {
            return info;
        }
        info.setWaitDeliveryCount(countOrders(supplierId,
                List.of(OrderEnum.State.WAIT_DELIVER)));
        info.setWaitPayCount(countOrders(supplierId,
                List.of(OrderEnum.State.MEMBER_WAIT_PAY, OrderEnum.State.CHANNEL_WAIT_PAY)));
        info.setPendingAfterSaleCount(countRefunds(supplierId));
        // 预警/违规/库存事实源未接入, 按产品确认项返回 0
        log.warn("[BI][supplier] 店铺预警/违规/库存紧张/售罄事实源未接入, 当前值返回 0: supplierId={}", supplierId);
        return info;
    }

    @Override
    public SupplierCurrentValueInfo current(Long supplierId) {
        SupplierCurrentValueInfo info = new SupplierCurrentValueInfo();
        if (supplierId == null) {
            return info;
        }
        info.setOnShelfSkuCount(Math.toIntExact(spuRepository.countOnShelfSku(supplierId)));
        SpuRpcQuery auditQuery = new SpuRpcQuery();
        auditQuery.setAccountId(supplierId);
        auditQuery.setAuditState(AuditEnum.State.AUDITING);
        info.setPendingAuditSkuCount(Math.toIntExact(spuFacade.countSpu(auditQuery)));

        List<Long> spuIds = supplierSpuIds(supplierId);
        if (!spuIds.isEmpty()) {
            info.setDistributedMarketCount(countDistributedMarkets(spuIds));
            info.setCoveredChannelCount(countCoveredChannels(spuIds));
        }

        PurseBalanceRpcVO promise = queryPurse(supplierId, PurseEnum.Type.PROMISE);
        info.setDepositAmount(promise == null || promise.getAmount() == null ? Money.ZERO : promise.getAmount());
        PurseBalanceRpcVO seat = queryPurse(supplierId, PurseEnum.Type.GOODS_SEAT);
        int total = seat == null || seat.getTotalAmount() == null ? 0
                : Math.toIntExact(seat.getTotalAmount().getCent());
        int left = seat == null || seat.getAmount() == null ? 0
                : Math.toIntExact(seat.getAmount().getCent());
        info.setSeatTotal(total);
        info.setSeatUsed(Math.max(0, total - left));
        return info;
    }

    private int countOrders(Long supplierId, List<OrderEnum.State> states) {
        OrderQuery query = new OrderQuery();
        query.setSupplierId(supplierId);
        query.setOrderStateList(states);
        Integer count = orderRepository.orderCount(query);
        return count == null ? 0 : count;
    }

    private int countRefunds(Long supplierId) {
        RefundQuery query = new RefundQuery();
        query.setSupplierId(supplierId);
        query.setRefundStateList(List.copyOf(RefundEnum.State.getRefundingStates()));
        Integer count = refundRepository.countRefund(query);
        return count == null ? 0 : count;
    }

    private List<Long> supplierSpuIds(Long supplierId) {
        SpuQuery query = new SpuQuery();
        query.setAccountId(supplierId);
        return spuRepository.listSelect(query).stream()
                .map(spu -> spu.getId())
                .filter(id -> id != null)
                .toList();
    }

    private int countDistributedMarkets(List<Long> spuIds) {
        GoodsRelationQuery query = new GoodsRelationQuery();
        query.setTargetIdList(spuIds);
        query.setRelationType(GoodsRelationEnum.GoodsRelation.MARKET_GOODS);
        List<MarketGoodsRelationDTO> relations = goodsRelationRepository.queryGoodsRelationListByDTO(query);
        if (relations == null || relations.isEmpty()) {
            return 0;
        }
        Set<Long> marketIds = new HashSet<>();
        for (MarketGoodsRelationDTO relation : relations) {
            if (relation.getMarketId() != null) {
                marketIds.add(relation.getMarketId());
            }
        }
        return marketIds.size();
    }

    private int countCoveredChannels(List<Long> spuIds) {
        StoreGoodsQuery query = new StoreGoodsQuery();
        query.setSpuIdList(spuIds);
        List<com.newzkl.platform.base.biz.store.model.dto.StoreGoodsDTO> goodsList =
                storeGoodsRepository.queryDistributionsList(query);
        if (goodsList == null || goodsList.isEmpty()) {
            return 0;
        }
        Set<Long> channelIds = new HashSet<>();
        goodsList.forEach(goods -> {
            if (goods.getChannelId() != null) {
                channelIds.add(goods.getChannelId());
            }
        });
        return channelIds.size();
    }

    private PurseBalanceRpcVO queryPurse(Long supplierId, PurseEnum.Type type) {
        AccountPurseRpcQuery query = new AccountPurseRpcQuery();
        query.setAccountId(supplierId);
        query.setIdentity(AccountEnum.Identity.SUPPLIER);
        query.setPurseType(type);
        List<PurseBalanceRpcVO> list = purseFacade.queryAccountPurse(query);
        return list == null || list.isEmpty() ? null : list.getFirst();
    }
}
