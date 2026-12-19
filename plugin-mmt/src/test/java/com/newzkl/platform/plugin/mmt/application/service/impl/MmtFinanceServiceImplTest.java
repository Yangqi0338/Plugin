package com.newzkl.platform.plugin.mmt.application.service.impl;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.newzkl.platform.base.common.core.model.exception.BusinessException;
import com.newzkl.platform.base.common.core.model.money.Money;
import com.newzkl.platform.base.common.ddd.model.enums.finance.EarningsEnum;
import com.newzkl.platform.base.common.ddd.model.enums.finance.PurseEnum;
import com.newzkl.platform.plugin.mmt.domain.adapt.api.MmtFinanceQueryApi;
import com.newzkl.platform.plugin.mmt.model.dto.MmtAlterRecordDTO;
import com.newzkl.platform.plugin.mmt.model.dto.MmtPaymentRecordDTO;
import com.newzkl.platform.plugin.mmt.model.dto.MmtPurseAggregateDTO;
import com.newzkl.platform.plugin.mmt.model.dto.MmtPurseUserDTO;
import com.newzkl.platform.plugin.mmt.model.req.MmtAlterRecordQuery;
import com.newzkl.platform.plugin.mmt.model.req.MmtPaymentRecordQuery;
import com.newzkl.platform.plugin.mmt.model.req.MmtPurseSummaryReq;
import com.newzkl.platform.plugin.mmt.model.req.MmtPurseUserQuery;
import com.newzkl.platform.plugin.mmt.model.res.MmtAlterRecordRes;
import com.newzkl.platform.plugin.mmt.model.res.MmtPaymentRecordRes;
import com.newzkl.platform.plugin.mmt.model.res.MmtPurseSummaryRes;
import com.newzkl.platform.plugin.mmt.model.res.MmtPurseUserRes;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
@DisplayName("MMT 财务账户应用服务")
class MmtFinanceServiceImplTest {

    @Mock
    private MmtFinanceQueryApi queryApi;

    @Test
    @DisplayName("采购金汇总: 已使用=total-amount")
    void purchaseSummaryCalculatesUsed() {
        MmtPurseAggregateDTO dto = new MmtPurseAggregateDTO();
        dto.setPurseType(PurseEnum.Type.PURCHASE);
        dto.setAmount(Money.of("300"));
        dto.setTotalAmount(Money.of("400"));
        when(queryApi.queryPurseAggregate(PurseEnum.Type.PURCHASE)).thenReturn(dto);
        MmtFinanceServiceImpl service = new MmtFinanceServiceImpl(queryApi);
        MmtPurseSummaryReq req = new MmtPurseSummaryReq();
        req.setPurseType(PurseEnum.Type.PURCHASE);

        MmtPurseSummaryRes res = service.purseSummary(req);

        assertEquals(300.0, res.getAmount().getAmount().doubleValue());
        assertEquals(400.0, res.getTotalAmount().getAmount().doubleValue());
        assertEquals(100.0, res.getUsedAmount().getAmount().doubleValue());
    }

    @Test
    @DisplayName("商品席位汇总: 按分转席并返回单席费用")
    void goodsSeatSummaryConvertsSeats() {
        MmtPurseAggregateDTO dto = new MmtPurseAggregateDTO();
        dto.setPurseType(PurseEnum.Type.GOODS_SEAT);
        dto.setAmount(Money.of(19L));
        dto.setTotalAmount(Money.of(50L));
        dto.setSeatPrice(Money.of("99"));
        when(queryApi.queryPurseAggregate(PurseEnum.Type.GOODS_SEAT)).thenReturn(dto);
        MmtFinanceServiceImpl service = new MmtFinanceServiceImpl(queryApi);
        MmtPurseSummaryReq req = new MmtPurseSummaryReq();
        req.setPurseType(PurseEnum.Type.GOODS_SEAT);

        MmtPurseSummaryRes res = service.purseSummary(req);

        assertEquals(19L, res.getRemainingSeats());
        assertEquals(50L, res.getTotalSeats());
        assertEquals(31L, res.getUsedSeats());
        assertEquals(99.0, res.getSeatPrice().getAmount().doubleValue());
    }

    @Test
    @DisplayName("余额与CCI币汇总: 返回待入账金额")
    void balanceAndCciSummaryReturnPending() {
        MmtPurseAggregateDTO balance = new MmtPurseAggregateDTO();
        balance.setPurseType(PurseEnum.Type.BALANCE);
        balance.setAmount(Money.of("999"));
        balance.setTotalAmount(Money.of("1200"));
        balance.setPendingEntryAmount(Money.of("9999"));
        when(queryApi.queryPurseAggregate(PurseEnum.Type.BALANCE)).thenReturn(balance);
        MmtFinanceServiceImpl service = new MmtFinanceServiceImpl(queryApi);
        MmtPurseSummaryReq req = new MmtPurseSummaryReq();
        req.setPurseType(PurseEnum.Type.BALANCE);

        MmtPurseSummaryRes res = service.purseSummary(req);

        assertEquals(999.0, res.getAmount().getAmount().doubleValue());
        assertEquals(9999.0, res.getPendingEntryAmount().getAmount().doubleValue());

        MmtPurseAggregateDTO cci = new MmtPurseAggregateDTO();
        cci.setPurseType(PurseEnum.Type.CCI_COIN);
        cci.setAmount(Money.of("10"));
        cci.setPendingEntryAmount(Money.of("20"));
        when(queryApi.queryPurseAggregate(PurseEnum.Type.CCI_COIN)).thenReturn(cci);
        MmtPurseSummaryReq cciReq = new MmtPurseSummaryReq();
        cciReq.setPurseType(PurseEnum.Type.CCI_COIN);
        MmtPurseSummaryRes cciRes = service.purseSummary(cciReq);
        assertEquals(20.0, cciRes.getPendingEntryAmount().getAmount().doubleValue());
    }

    @Test
    @DisplayName("汇总: 一期 CCI(14) 科目拒绝")
    void summaryRejectsCci14() {
        MmtFinanceServiceImpl service = new MmtFinanceServiceImpl(queryApi);
        MmtPurseSummaryReq req = new MmtPurseSummaryReq();
        req.setPurseType(PurseEnum.Type.CCI);

        assertThrows(BusinessException.class, () -> service.purseSummary(req));
    }

    @Test
    @DisplayName("用户列表: 映射账户字段与筛选透传")
    void purseUsersMapFields() {
        MmtPurseUserDTO dto = new MmtPurseUserDTO();
        dto.setAccountId(21L);
        dto.setNickname("会员丙");
        dto.setHead("head-21");
        dto.setSettledAmount(Money.of("50"));
        dto.setBalanceAmount(Money.of("100"));
        Page<MmtPurseUserDTO> page = new Page<>(1, 10, 1);
        page.setRecords(List.of(dto));
        when(queryApi.queryPurseUsers(any(MmtPurseUserQuery.class))).thenReturn(page);
        MmtFinanceServiceImpl service = new MmtFinanceServiceImpl(queryApi);
        MmtPurseUserQuery query = new MmtPurseUserQuery();
        query.setPurseType(PurseEnum.Type.BALANCE);
        query.setAccountId(21L);
        query.setNickname("丙");
        query.setPageNo(1);
        query.setPageSize(10);

        Page<MmtPurseUserRes> result = service.purseUsers(query);

        assertEquals(21L, result.getRecords().get(0).getAccountId());
        assertEquals("会员丙", result.getRecords().get(0).getNickname());
        assertEquals("head-21", result.getRecords().get(0).getHead());
        assertEquals(50.0, result.getRecords().get(0).getSettledAmount().getAmount().doubleValue());
        assertEquals(100.0, result.getRecords().get(0).getBalanceAmount().getAmount().doubleValue());
    }

    @Test
    @DisplayName("用户列表: 非余额/CCI币科目拒绝")
    void purseUsersRejectUnsupportedPurse() {
        MmtFinanceServiceImpl service = new MmtFinanceServiceImpl(queryApi);
        MmtPurseUserQuery query = new MmtPurseUserQuery();
        query.setPurseType(PurseEnum.Type.CCI);

        assertThrows(BusinessException.class, () -> service.purseUsers(query));
    }

    @Test
    @DisplayName("支付记录: 全量分页映射账户字段")
    void paymentRecordsMapAccountFields() {
        MmtPaymentRecordDTO dto = new MmtPaymentRecordDTO();
        dto.setAccountId(11L);
        dto.setAccountName("渠道商己");
        dto.setAccountHead("head-11");
        dto.setOrderNo("ORDER-11");
        Page<MmtPaymentRecordDTO> page = new Page<>(1, 10, 1);
        page.setRecords(List.of(dto));
        when(queryApi.queryPaymentRecords(any(MmtPaymentRecordQuery.class))).thenReturn(page);
        MmtFinanceServiceImpl service = new MmtFinanceServiceImpl(queryApi);
        MmtPaymentRecordQuery query = new MmtPaymentRecordQuery();
        query.setConsumeType(EarningsEnum.ConsumeType.RECHARGE);

        Page<MmtPaymentRecordRes> result = service.paymentRecords(query);

        assertEquals(11L, result.getRecords().get(0).getAccountId());
        assertEquals("渠道商己", result.getRecords().get(0).getAccountName());
        assertEquals("head-11", result.getRecords().get(0).getAccountHead());
        assertEquals("ORDER-11", result.getRecords().get(0).getOrderNo());
    }

    @Test
    @DisplayName("支付记录: 非法消费类型拒绝")
    void paymentRecordsRejectUnsupportedConsumeType() {
        MmtFinanceServiceImpl service = new MmtFinanceServiceImpl(queryApi);
        MmtPaymentRecordQuery query = new MmtPaymentRecordQuery();
        query.setConsumeType(EarningsEnum.ConsumeType.GOODS);

        assertThrows(BusinessException.class, () -> service.paymentRecords(query));
    }

    @Test
    @DisplayName("动账记录: 保留账户字段与 VO 字段")
    void alterRecordsMapFields() {
        MmtAlterRecordDTO alter = new MmtAlterRecordDTO();
        alter.setAccountId(12L);
        alter.setAccountName("渠道商庚");
        alter.setAccountHead("head-12");
        alter.setPurseType(PurseEnum.Type.PURCHASE);
        alter.setAmount(Money.of("8"));
        Page<MmtAlterRecordDTO> alterPage = new Page<>(1, 10, 1);
        alterPage.setRecords(List.of(alter));
        when(queryApi.queryAlterRecords(any(MmtAlterRecordQuery.class))).thenReturn(alterPage);
        MmtFinanceServiceImpl service = new MmtFinanceServiceImpl(queryApi);
        MmtAlterRecordQuery alterQuery = new MmtAlterRecordQuery();
        alterQuery.setPurseType(PurseEnum.Type.PURCHASE);

        Page<MmtAlterRecordRes> alterResult = service.alterRecords(alterQuery);

        assertEquals(12L, alterResult.getRecords().get(0).getAccountId());
        assertEquals("渠道商庚", alterResult.getRecords().get(0).getAccountName());
        assertEquals("head-12", alterResult.getRecords().get(0).getAccountHead());
        assertEquals("8.00", alterResult.getRecords().get(0).getAmount().toString());
    }

    @Test
    @DisplayName("动账记录: 不支持科目拒绝")
    void alterRecordsRejectUnsupportedPurse() {
        MmtFinanceServiceImpl service = new MmtFinanceServiceImpl(queryApi);
        MmtAlterRecordQuery query = new MmtAlterRecordQuery();
        query.setPurseType(PurseEnum.Type.GOODS_INCOME);

        assertThrows(BusinessException.class, () -> service.alterRecords(query));
    }
}
