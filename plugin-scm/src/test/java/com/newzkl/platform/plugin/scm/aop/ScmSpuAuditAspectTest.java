package com.newzkl.platform.plugin.scm.aop;

import com.newzkl.platform.base.biz.goods.application.goods.service.goods.GoodsQueryService;
import com.newzkl.platform.base.biz.goods.domain.spu.service.SpuDomain;
import com.newzkl.platform.base.biz.goods.model.goods.query.SpuQuery;
import com.newzkl.platform.base.biz.store.domain.storeGoods.StoreGoodsDomain;
import com.newzkl.platform.base.common.ddd.model.enums.audit.AuditEnum;
import com.newzkl.platform.plugin.audit.action.SpuAuditController;
import com.newzkl.platform.plugin.audit.action.cmd.SpuAuditPassCommand;
import com.newzkl.platform.plugin.audit.action.cmd.SpuAuditRefuseCommand;
import com.newzkl.platform.plugin.scm.application.service.SpuAuditService;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.aop.aspectj.annotation.AspectJProxyFactory;

import java.util.Map;

import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;

/**
 * 验证真实审核控制器的 Spring 切点，防止原始 ID 误查 A 侧同号商品。
 *
 * @author KC
 */
@ExtendWith(MockitoExtension.class)
class ScmSpuAuditAspectTest {

    @Mock
    private SpuAuditService auditService;
    @InjectMocks
    private ScmSpuAuditAspect aspect;

    @Test
    void pendingPageAndDetailShouldBypassLocalQueries() {
        SpuDomain domain = mock(SpuDomain.class);
        GoodsQueryService queries = mock(GoodsQueryService.class);
        AspectJProxyFactory factory = new AspectJProxyFactory(new SpuAuditController(null, domain, queries));
        factory.addAspect(aspect);
        SpuAuditController controller = factory.getProxy();

        SpuQuery query = new SpuQuery();
        controller.page(query);
        controller.detail(23L);

        verify(auditService).pendingPage(query);
        verify(auditService).pendingDetail(23L);
        verifyNoInteractions(domain, queries);
    }

    @Test
    void explicitHistoryQueryKeepsTheExistingPageHandler() {
        SpuDomain domain = mock(SpuDomain.class);
        AspectJProxyFactory factory = new AspectJProxyFactory(new SpuAuditController(null, domain, null));
        factory.addAspect(aspect);
        SpuAuditController controller = factory.getProxy();
        SpuQuery query = new SpuQuery();
        query.setAuditState(AuditEnum.State.SUCCESS);

        controller.page(query);

        verify(domain).spuAuditPage(query);
        verifyNoInteractions(auditService);
    }

    @Test
    void passAndRefuseShouldBypassLocalAuditAndSeatChanges() {
        var local = mock(com.newzkl.platform.plugin.audit.application.SpuAuditService.class);
        AspectJProxyFactory factory = new AspectJProxyFactory(new SpuAuditController(local, null, null));
        factory.addAspect(aspect);
        SpuAuditController controller = factory.getProxy();
        Map<Long, String> prices = Map.of(88L, "9.75");

        controller.pass(new SpuAuditPassCommand(23L, prices));
        controller.refuse(new SpuAuditRefuseCommand(24L, "缺少规格"));

        verify(auditService).approveSupplierSpu(23L, null, prices);
        verify(auditService).rejectSupplierSpu(24L, null, "缺少规格");
        verifyNoInteractions(local);
    }

    @Test
    void cancelChecksResolvedGoodsIdBeforeRemovingSelection() {
        StoreGoodsDomain store = mock(StoreGoodsDomain.class);
        AspectJProxyFactory factory = new AspectJProxyFactory(store);
        factory.addAspect(aspect);
        StoreGoodsDomain proxy = factory.getProxy();
        proxy.cancelSelected(23L, 99L);
        verify(auditService).checkCancelable(23L);
        verify(store).cancelSelected(23L, 99L);
    }
}
