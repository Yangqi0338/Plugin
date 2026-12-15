package com.newzkl.platform.plugin.audit.application.impl;

import com.newzkl.platform.base.biz.finance.application.purse.service.GoodsSeatService;
import com.newzkl.platform.base.biz.goods.application.goods.service.goods.GoodsQueryService;
import com.newzkl.platform.base.biz.goods.domain.spu.service.SpuDomain;
import com.newzkl.platform.base.biz.goods.facade.SpuAuditFacade;
import com.newzkl.platform.base.biz.goods.model.goods.vo.spu.SpuVO;
import com.newzkl.platform.base.common.core.model.constants.TokenConstants;
import com.newzkl.platform.base.common.core.model.exception.BusinessException;
import com.newzkl.platform.base.common.core.utils.spring.SecurityContextHolder;
import com.newzkl.platform.base.common.ddd.model.constant.SpuErrorCode;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InOrder;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.beans.factory.ObjectProvider;

import java.util.ArrayList;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.argThat;
import static org.mockito.Mockito.inOrder;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

/**
 * {@code SpuAuditServiceImpl} 审核编排测试
 *
 * <p>纯 JUnit 5 + Mockito。锁定「先 CAS 状态流转, 成功后动商品位」的顺序:
 * 状态流转抛 AUDIT_STATE 时不得再调扣位/退位, 避免重复扣位或重复退位。</p>
 *
 * @author KC
 */
@ExtendWith(MockitoExtension.class)
@DisplayName("SPU 审核应用服务")
class SpuAuditServiceImplTest {

    private static final Long SPU_ID = 30001L;

    private static final Long SUPPLIER_ID = 90001L;

    private static final String SPU_CODE = "SPU-001";

    @Mock
    private SpuDomain spuDomain;

    @Mock
    private GoodsQueryService goodsQueryService;

    @Mock
    private GoodsSeatService goodsSeatService;

    @Mock
    private ObjectProvider<SpuAuditFacade> provider;

    @Mock
    private SpuAuditFacade facade;

    private SpuAuditServiceImpl spuAuditService;

    @BeforeEach
    void setUp() {
        spuAuditService = new SpuAuditServiceImpl(spuDomain, goodsQueryService, goodsSeatService, provider);
        // SecurityUtils.getAccountId 以 String 取值后转 Long, 故上下文存字符串
        SecurityContextHolder.set(TokenConstants.DETAILS_ACCOUNT_ID, String.valueOf(SUPPLIER_ID));
    }

    /**
     * 测试结束清理线程上下文
     */
    @AfterEach
    void tearDown() {
        SecurityContextHolder.remove();
    }

    /**
     * 提交: 先 CAS 转待审核, 再扣 1 个商品位
     */
    @Test
    @DisplayName("提交审核: 先状态流转再扣位")
    void submitDeductsAfterCas() {
        when(goodsQueryService.spuVO(SPU_ID, false)).thenReturn(spu());

        spuAuditService.submit(SPU_ID);

        InOrder inOrder = inOrder(spuDomain, goodsSeatService);
        inOrder.verify(spuDomain).spuSubmit(SPU_ID);
        inOrder.verify(goodsSeatService).supplierSubmitSubGoodsSeat(SUPPLIER_ID, SPU_CODE);
    }

    /**
     * 重复提交: 状态流转抛 AUDIT_STATE, 不再扣位
     */
    @Test
    @DisplayName("提交审核: CAS 失败不扣位")
    void submitDoesNotDeductWhenCasFails() {
        when(goodsQueryService.spuVO(SPU_ID, false)).thenReturn(spu());
        org.mockito.Mockito.doThrow(new BusinessException(SpuErrorCode.AUDIT_STATE))
                .when(spuDomain).spuSubmit(SPU_ID);

        BusinessException ex = assertThrows(BusinessException.class, () -> spuAuditService.submit(SPU_ID));

        assertTrue(ex.equalsCode(SpuErrorCode.AUDIT_STATE));
        verify(goodsSeatService, never()).supplierSubmitSubGoodsSeat(any(), any());
    }

    /**
     * 拒绝: 先 CAS 转未通过, 再退 1 个商品位
     */
    @Test
    @DisplayName("审核拒绝: 先状态流转再退位")
    void refuseReturnsSeatAfterCas() {
        SpuVO spu = spu();
        when(goodsQueryService.spuVO(SPU_ID, false)).thenReturn(spu);

        when(provider.getIfAvailable()).thenReturn(facade);
        spuAuditService.refuse(SPU_ID, "图片不清晰");

        InOrder inOrder = inOrder(facade, goodsSeatService);
        inOrder.verify(facade).refuse(argThat(req -> SPU_ID.equals(req.getSpuId()) && "图片不清晰".equals(req.getReason())));
        inOrder.verify(goodsSeatService).goodsAuditFailAddGoodsSeat(SUPPLIER_ID, SPU_CODE);
    }

    /**
     * 重复拒绝: 状态流转抛错, 不重复退位
     */
    @Test
    @DisplayName("审核拒绝: CAS 失败不退位")
    void refuseDoesNotReturnWhenCasFails() {
        SpuVO spu = spu();
        when(goodsQueryService.spuVO(SPU_ID, false)).thenReturn(spu);
        when(provider.getIfAvailable()).thenReturn(facade);
        org.mockito.Mockito.doThrow(new BusinessException(SpuErrorCode.AUDIT_STATE))
                .when(facade).refuse(any());

        BusinessException ex = assertThrows(BusinessException.class,
                () -> spuAuditService.refuse(SPU_ID, "图片不清晰"));

        assertTrue(ex.equalsCode(SpuErrorCode.AUDIT_STATE));
        verify(goodsSeatService, never()).goodsAuditFailAddGoodsSeat(any(), any());
    }

    /**
     * 终止: 先 CAS 转终止, 再退位
     */
    @Test
    @DisplayName("审核终止: 先状态流转再退位")
    void stopReturnsSeatAfterCas() {
        SpuVO spu = spu();
        when(goodsQueryService.spuVO(SPU_ID, false)).thenReturn(spu);

        spuAuditService.stop(SPU_ID);

        InOrder inOrder = inOrder(spuDomain, goodsSeatService);
        inOrder.verify(spuDomain).spuAuditStop(spu);
        inOrder.verify(goodsSeatService).goodsAuditFailAddGoodsSeat(SUPPLIER_ID, SPU_CODE);
    }

    /**
     * 通过: 只落审核结果, 不动商品位 (提交时已扣, 通过不退)
     */
    @Test
    @DisplayName("审核通过: 不动商品位")
    void passKeepsSeat() {
        when(provider.getIfAvailable()).thenReturn(facade);
        Map<Long, String> prices = Map.of(123L, "19.90");
        spuAuditService.pass(SPU_ID, prices);
        verify(facade).pass(argThat(req -> SPU_ID.equals(req.getSpuId())
                && prices.equals(req.getSkuSalePriceMap()) && req.getPlatformSalePrice() == null));
        verify(goodsSeatService, never()).supplierSubmitSubGoodsSeat(any(), any());
        verify(goodsSeatService, never()).goodsAuditFailAddGoodsSeat(any(), any());
    }

    /**
     * 构造当前供应商的 SPU 视图
     *
     * @return SPU 视图
     */
    private SpuVO spu() {
        SpuVO spu = new SpuVO();
        spu.setId(SPU_ID);
        spu.setAccountId(SUPPLIER_ID);
        spu.setCode(SPU_CODE);
        spu.setSkuList(new ArrayList<>());
        return spu;
    }
}
