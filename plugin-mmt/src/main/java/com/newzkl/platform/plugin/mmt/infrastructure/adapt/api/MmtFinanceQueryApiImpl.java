package com.newzkl.platform.plugin.mmt.infrastructure.adapt.api;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.newzkl.platform.base.biz.finance.facade.PayFacade;
import com.newzkl.platform.base.biz.finance.facade.PurseFacade;
import com.newzkl.platform.base.biz.finance.facade.model.AccountAlterRecordRpcQuery;
import com.newzkl.platform.base.biz.finance.facade.model.AccountAlterRecordRpcVO;
import com.newzkl.platform.base.biz.finance.facade.model.PaymentRecordRpcQuery;
import com.newzkl.platform.base.biz.finance.facade.model.PaymentRecordRpcVO;
import com.newzkl.platform.base.biz.finance.facade.model.PurseAggregateRpcQuery;
import com.newzkl.platform.base.biz.finance.facade.model.PurseAggregateRpcVO;
import com.newzkl.platform.base.biz.finance.facade.model.PurseUserRpcQuery;
import com.newzkl.platform.base.biz.finance.facade.model.PurseUserRpcVO;
import com.newzkl.platform.base.common.ddd.infrastructure.rpc.RpcReference;
import com.newzkl.platform.base.common.ddd.model.enums.finance.PurseEnum;
import com.newzkl.platform.plugin.mmt.domain.adapt.api.MmtFinanceQueryApi;
import com.newzkl.platform.plugin.mmt.model.dto.MmtAlterRecordDTO;
import com.newzkl.platform.plugin.mmt.model.dto.MmtPaymentRecordDTO;
import com.newzkl.platform.plugin.mmt.model.dto.MmtPurseAggregateDTO;
import com.newzkl.platform.plugin.mmt.model.dto.MmtPurseUserDTO;
import com.newzkl.platform.plugin.mmt.model.req.MmtAlterRecordQuery;
import com.newzkl.platform.plugin.mmt.model.req.MmtPaymentRecordQuery;
import com.newzkl.platform.plugin.mmt.model.req.MmtPurseUserQuery;
import org.springframework.stereotype.Service;

import java.util.function.Function;

/**
 * MMT 财务账户查询出站端口实现
 */
@Service("mmtFinanceQueryApi")
public class MmtFinanceQueryApiImpl implements MmtFinanceQueryApi {

    @RpcReference
    private PurseFacade purseFacade;

    @RpcReference
    private PayFacade payFacade;

    @Override
    public MmtPurseAggregateDTO queryPurseAggregate(PurseEnum.Type purseType) {
        PurseAggregateRpcQuery query = new PurseAggregateRpcQuery();
        query.setPurseType(purseType);
        PurseAggregateRpcVO source = purseFacade.queryPurseAggregate(query);
        MmtPurseAggregateDTO target = new MmtPurseAggregateDTO();
        if (source != null) {
            target.setPurseType(source.getPurseType());
            target.setAmount(source.getAmount());
            target.setTotalAmount(source.getTotalAmount());
            target.setSeatPrice(source.getSeatPrice());
            target.setPendingEntryAmount(source.getPendingEntryAmount());
        }
        return target;
    }

    @Override
    public Page<MmtPaymentRecordDTO> queryPaymentRecords(MmtPaymentRecordQuery query) {
        PaymentRecordRpcQuery rpcQuery = new PaymentRecordRpcQuery();
        rpcQuery.setConsumeType(query.getConsumeType());
        rpcQuery.setOrderNo(query.getOrderNo());
        rpcQuery.setPayState(query.getPayState());
        rpcQuery.setPayTimeStart(query.getPayTimeStart());
        rpcQuery.setPayTimeEnd(query.getPayTimeEnd());
        rpcQuery.setPageNo(query.getPageNo());
        rpcQuery.setPageSize(query.getPageSize());
        return mapPage(payFacade.queryPaymentRecordPage(rpcQuery), this::toPaymentRecordDTO);
    }

    @Override
    public Page<MmtAlterRecordDTO> queryAlterRecords(MmtAlterRecordQuery query) {
        AccountAlterRecordRpcQuery rpcQuery = new AccountAlterRecordRpcQuery();
        rpcQuery.setPurseType(query.getPurseType());
        rpcQuery.setJoinRecordKey(query.getJoinRecordKey());
        rpcQuery.setAlterTypeList(query.getAlterTypeList());
        rpcQuery.setEarningAlterType(query.getEarningAlterType());
        rpcQuery.setCreateStartTime(query.getCreateStartTime());
        rpcQuery.setCreateEndTime(query.getCreateEndTime());
        rpcQuery.setPageNo(query.getPageNo());
        rpcQuery.setPageSize(query.getPageSize());
        return mapPage(purseFacade.queryAccountAlterRecordPage(rpcQuery), this::toAlterRecordDTO);
    }

    @Override
    public Page<MmtPurseUserDTO> queryPurseUsers(MmtPurseUserQuery query) {
        PurseUserRpcQuery rpcQuery = new PurseUserRpcQuery();
        rpcQuery.setPurseType(query.getPurseType());
        rpcQuery.setAccountId(query.getAccountId());
        rpcQuery.setNickname(query.getNickname());
        rpcQuery.setPageNo(query.getPageNo());
        rpcQuery.setPageSize(query.getPageSize());
        return mapPage(purseFacade.queryPurseUserPage(rpcQuery), this::toPurseUserDTO);
    }

    private MmtPurseUserDTO toPurseUserDTO(PurseUserRpcVO source) {
        MmtPurseUserDTO target = new MmtPurseUserDTO();
        target.setAccountId(source.getAccountId());
        target.setNickname(source.getNickname());
        target.setHead(source.getHead());
        target.setSettledAmount(source.getSettledAmount());
        target.setBalanceAmount(source.getBalanceAmount());
        return target;
    }

    private MmtPaymentRecordDTO toPaymentRecordDTO(PaymentRecordRpcVO source) {
        MmtPaymentRecordDTO target = new MmtPaymentRecordDTO();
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

    private MmtAlterRecordDTO toAlterRecordDTO(AccountAlterRecordRpcVO source) {
        MmtAlterRecordDTO target = new MmtAlterRecordDTO();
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
