package com.newzkl.platform.plugin.platform.infrastructure.aop;

import com.newzkl.platform.base.biz.goods.domain.brand.repository.BrandRepository;
import com.newzkl.platform.base.biz.goods.domain.spu.repository.SpuCategoryRepository;
import com.newzkl.platform.base.biz.order.domain.freight.repository.FreightTemplateRepository;
import com.newzkl.platform.base.biz.tenant.infrastructure.dao.TenantDAO;
import com.newzkl.platform.base.biz.tenant.infrastructure.entity.TenantDO;
import com.newzkl.platform.plugin.openapi.application.mq.DeveloperNotifySender;
import org.junit.jupiter.api.Test;
import org.springframework.aop.aspectj.annotation.AspectJProxyFactory;
import org.springframework.transaction.support.TransactionSynchronizationManager;
import org.springframework.transaction.support.TransactionSynchronizationUtils;

import java.util.List;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

class GoodsMetadataNotifyAspectTest {
    @org.junit.jupiter.api.BeforeAll
    static void initializeTenantMapping() {
        var config = new com.baomidou.mybatisplus.core.MybatisConfiguration();
        config.getTypeHandlerRegistry().register(com.newzkl.platform.base.common.ddd.model.dto.ExecutorDTO.class,
                com.baomidou.mybatisplus.extension.handlers.JacksonTypeHandler.class);
        config.getTypeHandlerRegistry().register(com.newzkl.platform.base.biz.tenant.model.vo.TenantExt.class,
                com.baomidou.mybatisplus.extension.handlers.JacksonTypeHandler.class);
        com.baomidou.mybatisplus.core.metadata.TableInfoHelper.initTableInfo(
                new org.apache.ibatis.builder.MapperBuilderAssistant(config, ""), TenantDO.class);
    }
    private static final String SIGNAL = "{\"eventType\":\"GOODS_METADATA_REFRESH\"}";
    private final TenantDAO tenants = mock(TenantDAO.class);
    private final DeveloperNotifySender sender = mock(DeveloperNotifySender.class);
    private final GoodsMetadataNotifyAspect aspect = new GoodsMetadataNotifyAspect(tenants, sender);

    private <T> T proxy(T target) {
        var factory = new AspectJProxyFactory(target);
        factory.addAspect(aspect);
        return factory.getProxy();
    }

    private TenantDO tenant(Long id) {
        var row = new TenantDO();
        row.setChannelId(id);
        return row;
    }

    @Test
    void writesCoalesceUntilCommitAndFanOutToDistinctTenantChannels() {
        when(tenants.selectList(any())).thenReturn(List.of(tenant(8L), tenant(8L), tenant(null), tenant(9L)));
        doThrow(new IllegalStateException()).when(sender).send(8L, SIGNAL);
        TransactionSynchronizationManager.initSynchronization();
        TransactionSynchronizationManager.setActualTransactionActive(true);
        try {
            var categories = proxy(mock(SpuCategoryRepository.class));
            var brands = proxy(mock(BrandRepository.class));
            var templates = proxy(mock(FreightTemplateRepository.class));
            categories.categorySave(null);
            categories.categoryEdit(null);
            categories.categoryDelete(List.of(1L));
            brands.brandSave(null);
            brands.brandEdit(null);
            brands.brandDelete(List.of(1L));
            templates.save(null);
            templates.update(null);
            templates.deleteByIds(List.of(1L));
            assertEquals(1, TransactionSynchronizationManager.getSynchronizations().size());
            verifyNoInteractions(tenants, sender);
            TransactionSynchronizationUtils.triggerAfterCommit();
            verify(sender, timeout(3000)).send(9L, SIGNAL);
            verify(sender).send(8L, SIGNAL);
            verifyNoMoreInteractions(sender);
        } finally {
            TransactionSynchronizationManager.clear();
        }
    }

    @Test
    void rollbackReadAndFailedWritesDoNotSend() {
        var target = mock(BrandRepository.class);
        var brands = proxy(target);
        doThrow(new IllegalStateException()).when(target).brandEdit(null);
        TransactionSynchronizationManager.initSynchronization();
        TransactionSynchronizationManager.setActualTransactionActive(true);
        try {
            brands.brandById(1L);
            assertThrows(IllegalStateException.class, () -> brands.brandEdit(null));
            assertTrue(TransactionSynchronizationManager.getSynchronizations().isEmpty());
            brands.brandDelete(List.of(1L));
            assertEquals(1, TransactionSynchronizationManager.getSynchronizations().size());
            TransactionSynchronizationUtils.triggerAfterCompletion(1);
            verifyNoInteractions(tenants, sender);
        } finally {
            TransactionSynchronizationManager.clear();
        }
    }

    @Test
    void nonTransactionalTemplateWriteSendsAfterReturning() {
        when(tenants.selectList(any())).thenReturn(List.of(tenant(7L)));
        proxy(mock(FreightTemplateRepository.class)).update(null);
        verify(sender, timeout(3000)).send(7L, SIGNAL);
    }
}
