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
import com.newzkl.platform.base.common.core.model.money.Money;
import com.newzkl.platform.base.common.ddd.model.enums.finance.EarningsEnum;
import com.newzkl.platform.base.common.ddd.model.enums.finance.PurseEnum;
import com.newzkl.platform.plugin.mmt.model.dto.MmtAlterRecordDTO;
import com.newzkl.platform.plugin.mmt.model.dto.MmtPaymentRecordDTO;
import com.newzkl.platform.plugin.mmt.model.dto.MmtPurseAggregateDTO;
import com.newzkl.platform.plugin.mmt.model.dto.MmtPurseUserDTO;
import com.newzkl.platform.plugin.mmt.model.req.MmtAlterRecordQuery;
import com.newzkl.platform.plugin.mmt.model.req.MmtPaymentRecordQuery;
import com.newzkl.platform.plugin.mmt.model.req.MmtPurseUserQuery;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
@DisplayName("MMT 财务查询出站适配")
class MmtFinanceQueryApiImplTest {

    @Mock
    private PurseFacade purseFacade;
    @Mock
    private PayFacade payFacade;

    @InjectMocks
    private MmtFinanceQueryApiImpl api;

    @Test
    @DisplayName("汇总: 调用财务 Facade 并转换结果")
    void queryPurseAggregateDelegates() {
        PurseAggregateRpcVO vo = new PurseAggregateRpcVO();
        vo.setPurseType(PurseEnum.Type.PURCHASE);
        vo.setAmount(Money.of("10"));
        vo.setTotalAmount(Money.of("20"));
        vo.setPendingEntryAmount(Money.of("30"));
        when(purseFacade.queryPurseAggregate(any(PurseAggregateRpcQuery.class))).thenReturn(vo);

        MmtPurseAggregateDTO result = api.queryPurseAggregate(PurseEnum.Type.PURCHASE);

        ArgumentCaptor<PurseAggregateRpcQuery> captor = ArgumentCaptor.forClass(PurseAggregateRpcQuery.class);
        verify(purseFacade).queryPurseAggregate(captor.capture());
        assertEquals(PurseEnum.Type.PURCHASE, captor.getValue().getPurseType());
        assertEquals(10.0, result.getAmount().getAmount().doubleValue());
        assertEquals(20.0, result.getTotalAmount().getAmount().doubleValue());
        assertEquals(30.0, result.getPendingEntryAmount().getAmount().doubleValue());
    }

    @Test
    @DisplayName("用户列表: 查询条件透传并映射结果")
    void queryPurseUsersDelegates() {
        PurseUserRpcVO vo = new PurseUserRpcVO();
        vo.setAccountId(7L);
        vo.setNickname("会员乙");
        vo.setHead("head-7");
        vo.setSettledAmount(Money.of("88"));
        vo.setBalanceAmount(Money.of("99"));
        Page<PurseUserRpcVO> page = new Page<>(1, 10, 1);
        page.setRecords(List.of(vo));
        when(purseFacade.queryPurseUserPage(any(PurseUserRpcQuery.class))).thenReturn(page);
        MmtPurseUserQuery query = new MmtPurseUserQuery();
        query.setPurseType(PurseEnum.Type.BALANCE);
        query.setAccountId(7L);
        query.setNickname("乙");
        query.setPageNo(1);
        query.setPageSize(10);

        Page<MmtPurseUserDTO> result = api.queryPurseUsers(query);

        ArgumentCaptor<PurseUserRpcQuery> captor = ArgumentCaptor.forClass(PurseUserRpcQuery.class);
        verify(purseFacade).queryPurseUserPage(captor.capture());
        assertEquals(PurseEnum.Type.BALANCE, captor.getValue().getPurseType());
        assertEquals(7L, captor.getValue().getAccountId());
        assertEquals("乙", captor.getValue().getNickname());
        assertEquals("会员乙", result.getRecords().get(0).getNickname());
        assertEquals(88.0, result.getRecords().get(0).getSettledAmount().getAmount().doubleValue());
    }

    @Test
    @DisplayName("支付记录: 查询条件透传并映射账户字段")
    void queryPaymentRecordsMapsQueryAndRows() {
        PaymentRecordRpcVO vo = new PaymentRecordRpcVO();
        vo.setAccountId(2L);
        vo.setAccountName("渠道商壬");
        vo.setAccountHead("head-2");
        vo.setPackageName("基础席位包");
        Page<PaymentRecordRpcVO> page = new Page<>(1, 10, 1);
        page.setRecords(List.of(vo));
        when(payFacade.queryPaymentRecordPage(any(PaymentRecordRpcQuery.class))).thenReturn(page);
        MmtPaymentRecordQuery query = new MmtPaymentRecordQuery();
        query.setConsumeType(EarningsEnum.ConsumeType.GOODS_SEAT);
        query.setOrderNo("ORDER-2");
        query.setPageNo(1);
        query.setPageSize(10);

        Page<MmtPaymentRecordDTO> result = api.queryPaymentRecords(query);

        ArgumentCaptor<PaymentRecordRpcQuery> captor = ArgumentCaptor.forClass(PaymentRecordRpcQuery.class);
        verify(payFacade).queryPaymentRecordPage(captor.capture());
        assertEquals(EarningsEnum.ConsumeType.GOODS_SEAT, captor.getValue().getConsumeType());
        assertEquals("ORDER-2", captor.getValue().getOrderNo());
        assertEquals(2L, result.getRecords().get(0).getAccountId());
        assertEquals("渠道商壬", result.getRecords().get(0).getAccountName());
        assertEquals("head-2", result.getRecords().get(0).getAccountHead());
        assertEquals("基础席位包", result.getRecords().get(0).getPackageName());
    }

    @Test
    @DisplayName("动账记录: 查询条件透传")
    void queryAlterRecordsMapsQuery() {
        AccountAlterRecordRpcVO vo = new AccountAlterRecordRpcVO();
        vo.setAccountId(4L);
        vo.setAccountName("渠道商癸");
        vo.setAccountHead("head-4");
        Page<AccountAlterRecordRpcVO> page = new Page<>(1, 10, 1);
        page.setRecords(List.of(vo));
        when(purseFacade.queryAccountAlterRecordPage(any(AccountAlterRecordRpcQuery.class))).thenReturn(page);
        MmtAlterRecordQuery query = new MmtAlterRecordQuery();
        query.setPurseType(PurseEnum.Type.PURCHASE);
        query.setJoinRecordKey("ORDER-4");

        Page<MmtAlterRecordDTO> result = api.queryAlterRecords(query);

        ArgumentCaptor<AccountAlterRecordRpcQuery> captor = ArgumentCaptor.forClass(AccountAlterRecordRpcQuery.class);
        verify(purseFacade).queryAccountAlterRecordPage(captor.capture());
        assertEquals(PurseEnum.Type.PURCHASE, captor.getValue().getPurseType());
        assertEquals("ORDER-4", captor.getValue().getJoinRecordKey());
        assertEquals(4L, result.getRecords().get(0).getAccountId());
        assertEquals("渠道商癸", result.getRecords().get(0).getAccountName());
        assertEquals("head-4", result.getRecords().get(0).getAccountHead());
    }
}
