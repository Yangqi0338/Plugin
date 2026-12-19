package com.newzkl.platform.plugin.mmt.application.service.impl;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.newzkl.platform.base.common.core.model.exception.BaseErrorCode;
import com.newzkl.platform.base.common.core.model.exception.ThrowsException;
import com.newzkl.platform.base.common.core.model.money.Money;
import com.newzkl.platform.base.common.ddd.model.enums.finance.EarningsEnum;
import com.newzkl.platform.base.common.ddd.model.enums.finance.PurseEnum;
import com.newzkl.platform.plugin.mmt.application.service.MmtFinanceService;
import com.newzkl.platform.plugin.mmt.domain.adapt.api.MmtFinanceQueryApi;
import com.newzkl.platform.plugin.mmt.model.dto.MmtAlterRecordDTO;
import com.newzkl.platform.plugin.mmt.model.dto.MmtPaymentRecordDTO;
import com.newzkl.platform.plugin.mmt.model.dto.MmtPurseAggregateDTO;
import com.newzkl.platform.plugin.mmt.model.dto.MmtPurseUserDTO;
import com.newzkl.platform.plugin.mmt.model.req.MmtAlterRecordQuery;
import com.newzkl.platform.plugin.mmt.model.req.MmtPaymentRecordQuery;
import com.newzkl.platform.plugin.mmt.model.req.MmtPurseUserQuery;
import com.newzkl.platform.plugin.mmt.model.req.MmtPurseSummaryReq;
import com.newzkl.platform.plugin.mmt.model.res.MmtAlterRecordRes;
import com.newzkl.platform.plugin.mmt.model.res.MmtPaymentRecordRes;
import com.newzkl.platform.plugin.mmt.model.res.MmtPurseSummaryRes;
import com.newzkl.platform.plugin.mmt.model.res.MmtPurseUserRes;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.util.function.Function;

/**
 * MMT 财务账户查询应用服务实现
 */
@Service
@RequiredArgsConstructor
public class MmtFinanceServiceImpl implements MmtFinanceService {

    private final MmtFinanceQueryApi queryApi;

    @Override
    public MmtPurseSummaryRes purseSummary(MmtPurseSummaryReq req) {
        ThrowsException.isTrue(req == null || req.getPurseType() == null
                        || (req.getPurseType() != PurseEnum.Type.PURCHASE
                        && req.getPurseType() != PurseEnum.Type.GOODS_SEAT
                        && req.getPurseType() != PurseEnum.Type.GOODS_INCOME
                        && req.getPurseType() != PurseEnum.Type.BALANCE
                        && req.getPurseType() != PurseEnum.Type.CCI_COIN),
                BaseErrorCode.PARAM, "MMT 钱包汇总仅支持采购金、商品席位、结算账户、余额与CCI币科目");
        MmtPurseAggregateDTO dto = queryApi.queryPurseAggregate(req.getPurseType());
        Money amount = dto == null || dto.getAmount() == null ? Money.ZERO : dto.getAmount();
        Money totalAmount = dto == null || dto.getTotalAmount() == null ? Money.ZERO : dto.getTotalAmount();
        MmtPurseSummaryRes res = new MmtPurseSummaryRes();
        res.setPurseType(req.getPurseType());
        res.setAmount(amount);
        res.setTotalAmount(totalAmount);
        if (req.getPurseType() == PurseEnum.Type.BALANCE || req.getPurseType() == PurseEnum.Type.CCI_COIN) {
            res.setPendingEntryAmount(dto == null || dto.getPendingEntryAmount() == null
                    ? Money.ZERO : dto.getPendingEntryAmount());
        }
        if (req.getPurseType() == PurseEnum.Type.PURCHASE) {
            res.setUsedAmount(totalAmount.subtract(amount));
        } else if (req.getPurseType() == PurseEnum.Type.GOODS_SEAT) {
            long remaining = amount.getCent();
            long total = totalAmount.getCent();
            res.setRemainingSeats(remaining);
            res.setTotalSeats(total);
            res.setUsedSeats(total - remaining);
            res.setSeatPrice(dto == null ? null : dto.getSeatPrice());
        }
        return res;
    }

    @Override
    public Page<MmtPaymentRecordRes> paymentRecords(MmtPaymentRecordQuery query) {
        ThrowsException.isTrue(query == null || (query.getConsumeType() != EarningsEnum.ConsumeType.RECHARGE
                        && query.getConsumeType() != EarningsEnum.ConsumeType.GOODS_SEAT),
                BaseErrorCode.PARAM, "MMT 支付记录仅支持采购金充值与商品席位购买");
        Page<MmtPaymentRecordDTO> page = queryApi.queryPaymentRecords(query);
        return mapPage(page, this::toPaymentRecordRes);
    }

    @Override
    public Page<MmtAlterRecordRes> alterRecords(MmtAlterRecordQuery query) {
        ThrowsException.isTrue(query == null || (query.getPurseType() != PurseEnum.Type.PURCHASE
                        && query.getPurseType() != PurseEnum.Type.GOODS_SEAT),
                BaseErrorCode.PARAM, "MMT 动账记录仅支持采购金与商品席位科目");
        Page<MmtAlterRecordDTO> page = queryApi.queryAlterRecords(query);
        return mapPage(page, this::toAlterRecordRes);
    }

    @Override
    public Page<MmtPurseUserRes> purseUsers(MmtPurseUserQuery query) {
        ThrowsException.isTrue(query == null || (query.getPurseType() != PurseEnum.Type.BALANCE
                        && query.getPurseType() != PurseEnum.Type.CCI_COIN),
                BaseErrorCode.PARAM, "MMT 用户列表仅支持余额与CCI币科目");
        Page<MmtPurseUserDTO> page = queryApi.queryPurseUsers(query);
        return mapPage(page, this::toPurseUserRes);
    }

    private MmtPurseUserRes toPurseUserRes(MmtPurseUserDTO source) {
        MmtPurseUserRes target = new MmtPurseUserRes();
        target.setAccountId(source.getAccountId());
        target.setNickname(source.getNickname());
        target.setHead(source.getHead());
        target.setSettledAmount(source.getSettledAmount());
        target.setBalanceAmount(source.getBalanceAmount());
        return target;
    }

    private MmtPaymentRecordRes toPaymentRecordRes(MmtPaymentRecordDTO source) {
        MmtPaymentRecordRes target = new MmtPaymentRecordRes();
        target.setAccountId(source.getAccountId());
        target.setAccountName(source.getAccountName());
        target.setAccountHead(source.getAccountHead());
        target.setOrderNo(source.getOrderNo());
        target.setTradeNo(source.getTradeNo());
        target.setPayAmount(source.getPayAmount());
        target.setPayState(source.getPayState());
        target.setPayTime(source.getPayTime());
        target.setPackageName(source.getPackageName());
        return target;
    }

    private MmtAlterRecordRes toAlterRecordRes(MmtAlterRecordDTO source) {
        MmtAlterRecordRes target = new MmtAlterRecordRes();
        target.setAccountId(source.getAccountId());
        target.setAccountName(source.getAccountName());
        target.setAccountHead(source.getAccountHead());
        target.setAccountType(source.getAccountType());
        target.setPurseType(source.getPurseType());
        target.setAlterType(source.getAlterType());
        target.setEarningAlterType(source.getEarningAlterType());
        target.setAmount(source.getAmount());
        target.setSeatNum(source.getSeatNum());
        target.setComputingNum(source.getComputingNum());
        target.setTimesNum(source.getTimesNum());
        target.setJoinRecordId(source.getJoinRecordId());
        target.setJoinRecordKey(source.getJoinRecordKey());
        target.setRemark(source.getRemark());
        target.setCreateTime(source.getCreateTime());
        return target;
    }

    private <S, T> Page<T> mapPage(Page<S> source, Function<S, T> mapper) {
        if (source == null) {
            return new Page<>();
        }
        Page<T> target = new Page<>(source.getCurrent(), source.getSize(), source.getTotal());
        target.setRecords(source.getRecords().stream().map(mapper).toList());
        return target;
    }
}
