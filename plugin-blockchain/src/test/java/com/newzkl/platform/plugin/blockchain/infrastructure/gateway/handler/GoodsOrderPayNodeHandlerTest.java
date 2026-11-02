package com.newzkl.platform.plugin.blockchain.infrastructure.gateway.handler;

import cn.hutool.json.JSONUtil;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.newzkl.platform.base.biz.order.application.service.QueryService;
import com.newzkl.platform.base.biz.order.facade.OrderEvidenceFacade;
import com.newzkl.platform.base.biz.order.facade.model.order.OrderEvidenceRpcReq;
import com.newzkl.platform.base.biz.order.model.vo.OrderAmountVO;
import com.newzkl.platform.base.biz.order.model.vo.OrderRes;
import com.newzkl.platform.base.common.core.model.money.Money;
import com.newzkl.platform.base.common.ddd.model.enums.finance.PurseEnum;
import com.newzkl.platform.plugin.blockchain.model.dto.BlockEvidenceDTO;
import com.newzkl.platform.base.common.ddd.model.enums.blockchain.BlockchainEnum.BizType;
import com.newzkl.platform.base.common.ddd.model.enums.blockchain.BlockchainEnum.State;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.lang.reflect.Field;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

/**
 * {@code GoodsOrderPayNodeHandler} 行为测试
 *
 * @author noah
 */
@ExtendWith(MockitoExtension.class)
@DisplayName("订单支付节点: 事件固定 + 按 orderId 查交易单按角色出多条记录 + 上链成功回写订单")
class GoodsOrderPayNodeHandlerTest {

    @Mock
    private QueryService orderQueryService;

    @Mock
    private OrderEvidenceFacade orderEvidenceFacade;

    private OrderPayNodeHandler handler;

    @BeforeEach
    void setUp() throws Exception {
        handler = new OrderPayNodeHandler(orderQueryService);
        // @RpcReference 字段注入不走构造器, 单测经反射注入 mock
        Field field = OrderPayNodeHandler.class.getDeclaredField("orderEvidenceFacade");
        field.setAccessible(true);
        field.set(handler, orderEvidenceFacade);
    }

    /**
     * 构造单条结果的交易单分页
     */
    private Page<OrderRes> pageOf(OrderRes agg) {
        Page<OrderRes> page = new Page<>();
        page.setRecords(List.of(agg));
        return page;
    }

    /**
     * 构造三角色归属齐全的交易单
     */
    private OrderRes fullOrder() {
        OrderRes agg = new OrderRes();
        agg.setOrderNo("OD20261006001");
        agg.setSupplierId(77L);
        agg.setChannelId(88L);
        agg.setMemberId(99L);
        OrderAmountVO amountVO = new OrderAmountVO();
        amountVO.setPayAmount(new Money(1234L));
        agg.setAmount(amountVO);
        return agg;
    }

    @Test
    @DisplayName("事件声明为 goodsorder:paysuccess")
    void event_isGoodsOrderPaySuccess() {
        assertEquals("goodsorder:paysuccess", handler.event());
    }

    @Test
    @DisplayName("组装: 三角色归属齐全, 按 chainRoles 出供应商/渠道商/客户三条记录")
    void build_fullOwnership_producesThreeRoleRecords() {
        when(orderQueryService.orderAggVOList(any())).thenReturn(pageOf(fullOrder()));
        String message = "{\"orderId\":88,\"amount\":1234}";

        List<BlockEvidenceDTO> records = handler.build(JSONUtil.parseObj(message));

        assertEquals(3, records.size());
        assertEquals(List.of(
                PurseEnum.User.SUPPLIER.getCode(),
                PurseEnum.User.CHANNEL.getCode(),
                PurseEnum.User.MEMBER.getCode()), records.stream().map(BlockEvidenceDTO::getAccountType).toList());
        assertEquals(List.of(77L, 88L, 99L), records.stream().map(BlockEvidenceDTO::getAccountId).toList());
        for (BlockEvidenceDTO record : records) {
            assertEquals(BizType.ORDER_PAY, record.getBizType());
            assertEquals("88", record.getBizNo());
            assertEquals("交易单 OD20261006001 支付成功，支付金额 12.34 元", record.getSummary());
        }
    }

    @Test
    @DisplayName("组装: 渠道商归属缺失, 跳过该角色只出其余两条")
    void build_channelOwnershipMissing_skipsChannelRole() {
        OrderRes agg = fullOrder();
        agg.setChannelId(null);
        when(orderQueryService.orderAggVOList(any())).thenReturn(pageOf(agg));

        List<BlockEvidenceDTO> records = handler.build(JSONUtil.parseObj("{\"orderId\":88,\"amount\":1234}"));

        assertEquals(2, records.size());
        assertEquals(List.of(
                PurseEnum.User.SUPPLIER.getCode(),
                PurseEnum.User.MEMBER.getCode()), records.stream().map(BlockEvidenceDTO::getAccountType).toList());
    }

    @Test
    @DisplayName("交易单据查询为空: 不产生存证记录")
    void build_orderNotFound_returnsEmpty() {
        Page<OrderRes> emptyPage = new Page<>();
        emptyPage.setRecords(List.of());
        when(orderQueryService.orderAggVOList(any())).thenReturn(emptyPage);

        List<BlockEvidenceDTO> records = handler.build(JSONUtil.parseObj("{\"orderId\":88}"));

        assertTrue(records.isEmpty());
    }

    @Test
    @DisplayName("负载缺 orderId: 不命中不产生脏记录")
    void build_missingBizNo_returnsEmpty() {
        List<BlockEvidenceDTO> records = handler.build(JSONUtil.parseObj("{}"));

        assertTrue(records.isEmpty());
    }

    @Test
    @DisplayName("onChainSuccess: 按订单主键回写存证三字段 (状态码/编号/交易hash)")
    void onChainSuccess_marksOrderEvidence() {
        BlockEvidenceDTO record = new BlockEvidenceDTO();
        record.setBizType(BizType.ORDER_PAY);
        record.setBizNo("88");
        record.setEvidenceState(State.SUCCESS);
        record.setEvidenceNo("CKC-20261007-kw9x2pq4f7r");
        record.setChainTxHash("0x7ac2_f103");

        handler.onChainSuccess(record);

        verify(orderEvidenceFacade).markEvidence(OrderEvidenceRpcReq.of(88L, State.SUCCESS.getCode(),
                "CKC-20261007-kw9x2pq4f7r", "0x7ac2_f103"));
    }

    @Test
    @DisplayName("onChainSuccess: 伪存证交易 hash 为 null 照常透传")
    void onChainSuccess_nullChainTxHash_passesThrough() {
        BlockEvidenceDTO record = new BlockEvidenceDTO();
        record.setBizType(BizType.ORDER_PAY);
        record.setBizNo("88");
        record.setEvidenceState(State.SUCCESS);
        record.setEvidenceNo("CKC-20261007-kw9x2pq4f7r");
        record.setChainTxHash(null);

        assertDoesNotThrow(() -> handler.onChainSuccess(record));

        verify(orderEvidenceFacade).markEvidence(OrderEvidenceRpcReq.of(88L, State.SUCCESS.getCode(),
                "CKC-20261007-kw9x2pq4f7r", null));
    }

    @Test
    @DisplayName("onChainSuccess: bizNo 非数字异常上抛 (不吞, 触发整体回滚重试)")
    void onChainSuccess_nonNumericBizNo_throws() {
        BlockEvidenceDTO record = new BlockEvidenceDTO();
        record.setBizType(BizType.ORDER_PAY);
        record.setBizNo("OD20261006001");
        record.setEvidenceState(State.SUCCESS);
        record.setEvidenceNo("CKC-20261007-kw9x2pq4f7r");
        record.setChainTxHash("0x7ac2_f103");

        assertThrows(NumberFormatException.class, () -> handler.onChainSuccess(record));
    }
}
