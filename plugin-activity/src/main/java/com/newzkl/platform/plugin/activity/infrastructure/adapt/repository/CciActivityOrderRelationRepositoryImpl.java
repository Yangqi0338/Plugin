package com.newzkl.platform.plugin.activity.infrastructure.adapt.repository;

import com.baomidou.mybatisplus.core.conditions.update.LambdaUpdateWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.newzkl.platform.plugin.activity.domain.adapt.repository.CciActivityOrderRelationRepository;
import com.newzkl.platform.plugin.activity.infrastructure.dao.CciActivityOrderRelationDAO;
import com.newzkl.platform.plugin.activity.infrastructure.entity.CciActivityOrderRelationDO;
import com.newzkl.platform.plugin.activity.model.dto.CciActivityOrderRelationDTO;
import com.newzkl.platform.plugin.activity.model.dto.CciMonthAggregationDTO;
import com.newzkl.platform.plugin.activity.model.dto.CciMonthRevenueRowDTO;
import com.newzkl.platform.plugin.activity.model.query.CciBillOrderQuery;
import com.newzkl.platform.base.common.core.model.money.Money;
import com.newzkl.platform.base.common.core.mybatis.handler.IEnumCommaListTypeHandler;
import com.newzkl.platform.base.common.core.mybatis.support.RepositorySupport;
import com.newzkl.platform.base.common.core.utils.common.TransferUtils;
import com.newzkl.platform.base.common.ddd.model.enums.market.CciActivityEnum;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Repository;

import java.time.LocalDateTime;
import java.util.Collections;
import java.util.List;

/**
 * CCI 活动订单关联仓储实现
 *
 * @author noah
 */
@Repository
@RequiredArgsConstructor
public class CciActivityOrderRelationRepositoryImpl extends RepositorySupport implements CciActivityOrderRelationRepository {

    private final CciActivityOrderRelationDAO cciActivityOrderRelationDAO;

    @Override
    public CciActivityOrderRelationDTO byOrderId(Long orderId) {
        return TransferUtils.transfer(cciActivityOrderRelationDAO.selectOne(cciActivityOrderRelationDAO.getLw(orderId)), CciActivityOrderRelationDTO.class);
    }

    @Override
    public int create(CciActivityOrderRelationDTO dto) {
        CciActivityOrderRelationDO entity = TransferUtils.transfer(dto, CciActivityOrderRelationDO.class);
        cciActivityOrderRelationDAO.insert(entity);
        return 1;
    }

    @Override
    public int updatePayment(Long orderId, Long reporterAccountId, Money payAmount, Money balancePayAmount, Money cciPayAmount) {
        // 仅补写非空字段, 已落值不被覆盖 (组合支付回补与事件绑定竞态安全)
        LambdaUpdateWrapper<CciActivityOrderRelationDO> wrapper = new LambdaUpdateWrapper<CciActivityOrderRelationDO>()
                .eq(CciActivityOrderRelationDO::getOrderId, orderId)
                .set(reporterAccountId != null, CciActivityOrderRelationDO::getReporterAccountId, reporterAccountId)
                .set(payAmount != null, CciActivityOrderRelationDO::getPayAmount, payAmount)
                .set(balancePayAmount != null, CciActivityOrderRelationDO::getBalancePayAmount, balancePayAmount)
                .set(cciPayAmount != null, CciActivityOrderRelationDO::getCciPayAmount, cciPayAmount);
        return cciActivityOrderRelationDAO.update(null, wrapper);
    }

    @Override
    public int updateRevenueSnapshot(Long orderId, Money goodsAmount, Long spuId) {
        // 仅补写非空字段, 已落值不被覆盖 (支付事件绑定竞态安全)
        LambdaUpdateWrapper<CciActivityOrderRelationDO> wrapper = new LambdaUpdateWrapper<CciActivityOrderRelationDO>()
                .eq(CciActivityOrderRelationDO::getOrderId, orderId)
                .set(goodsAmount != null, CciActivityOrderRelationDO::getGoodsAmount, goodsAmount)
                .set(spuId != null, CciActivityOrderRelationDO::getSpuId, spuId);
        return cciActivityOrderRelationDAO.update(null, wrapper);
    }

    @Override
    public int updateSnapshot(Long orderId, CciActivityEnum.SettleNode settleNode, List<CciActivityEnum.RefundFlag> refundLimitList) {
        // 仅补写非空字段, 已落值不被覆盖 (组合支付回补与事件绑定竞态安全)
        LambdaUpdateWrapper<CciActivityOrderRelationDO> wrapper = new LambdaUpdateWrapper<CciActivityOrderRelationDO>()
                .eq(CciActivityOrderRelationDO::getOrderId, orderId)
                .set(settleNode != null, CciActivityOrderRelationDO::getSettleNode, settleNode)
                .set(refundLimitList != null, CciActivityOrderRelationDO::getRefundLimitList, refundLimitList,
                        "typeHandler=" + IEnumCommaListTypeHandler.class.getName());
        return cciActivityOrderRelationDAO.update(null, wrapper);
    }

    @Override
    public int updateCommissionTotal(Long orderId, Money commissionBalanceTotal, Money commissionCciTotal) {
        LambdaUpdateWrapper<CciActivityOrderRelationDO> wrapper = new LambdaUpdateWrapper<CciActivityOrderRelationDO>()
                .eq(CciActivityOrderRelationDO::getOrderId, orderId)
                .set(CciActivityOrderRelationDO::getCommissionBalanceTotal, commissionBalanceTotal)
                .set(CciActivityOrderRelationDO::getCommissionCciTotal, commissionCciTotal);
        return cciActivityOrderRelationDAO.update(null, wrapper);
    }

    @Override
    public List<CciActivityOrderRelationDTO> listByOrderIds(List<Long> orderIds) {
        if (orderIds == null || orderIds.isEmpty()) {
            return Collections.emptyList();
        }
        List<CciActivityOrderRelationDO> entityList = cciActivityOrderRelationDAO.selectList(cciActivityOrderRelationDAO.getLwIn(orderIds));
        return TransferUtils.transfers(entityList, CciActivityOrderRelationDTO.class);
    }

    @Override
    public CciMonthAggregationDTO aggregateByWindow(LocalDateTime start, LocalDateTime end) {
        return cciActivityOrderRelationDAO.aggregateByWindow(start, end);
    }

    @Override
    public int existsBuyerInWindow(LocalDateTime start, LocalDateTime end, Long orderId, Long accountId) {
        return cciActivityOrderRelationDAO.existsBuyerInWindow(start, end, orderId, accountId);
    }

    @Override
    public int existsSpuInWindow(LocalDateTime start, LocalDateTime end, Long orderId, Long spuId) {
        return cciActivityOrderRelationDAO.existsSpuInWindow(start, end, orderId, spuId);
    }

    @Override
    public List<CciMonthRevenueRowDTO> listRevenueWindow(LocalDateTime start, LocalDateTime end, Long lastOrderId, int limit) {
        return cciActivityOrderRelationDAO.listRevenueWindow(start, end, lastOrderId, limit);
    }

    @Override
    public Page<CciActivityOrderRelationDTO> pageOrder(CciBillOrderQuery query, LocalDateTime start, LocalDateTime end) {
        Page<CciActivityOrderRelationDO> page = cciActivityOrderRelationDAO.selectPage(RepositorySupport.page(query), cciActivityOrderRelationDAO.getLw(query, start, end));
        return TransferUtils.transferPage(page, CciActivityOrderRelationDTO.class);
    }
}
