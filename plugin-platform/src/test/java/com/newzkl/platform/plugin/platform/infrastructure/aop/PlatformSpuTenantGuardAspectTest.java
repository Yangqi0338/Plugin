package com.newzkl.platform.plugin.platform.infrastructure.aop;

import com.newzkl.platform.base.biz.tenant.domain.context.TenantContext;
import com.newzkl.platform.base.common.core.model.exception.BusinessException;
import com.newzkl.platform.plugin.platform.infrastructure.dao.PlatformSpuDAO;
import com.newzkl.platform.plugin.platform.infrastructure.dao.PlatformSupplierDAO;
import com.newzkl.platform.plugin.platform.infrastructure.entity.PlatformSpuDO;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

/**
 * 自营平台 SPU 上下架租户守卫测试
 *
 * @author KC
 */
class PlatformSpuTenantGuardAspectTest {

    private final PlatformSpuDAO spuDAO = mock(PlatformSpuDAO.class);
    private final PlatformSupplierDAO supplierDAO = mock(PlatformSupplierDAO.class);
    private final PlatformSpuTenantGuardAspect aspect = new PlatformSpuTenantGuardAspect(spuDAO, supplierDAO);

    @Test
    void shouldAllowOwnTenantSpu() {
        PlatformSpuDO spu = new PlatformSpuDO();
        spu.setId(1L);
        spu.setTenantId(100L);
        when(spuDAO.selectById(1L)).thenReturn(spu);

        TenantContext.runWithTenant(100L,
                () -> assertDoesNotThrow(() -> aspect.checkTenant(null, List.of(1L))));
    }

    @Test
    void shouldRejectOtherTenantSpu() {
        PlatformSpuDO spu = new PlatformSpuDO();
        spu.setId(1L);
        spu.setTenantId(200L);
        when(spuDAO.selectById(1L)).thenReturn(spu);

        TenantContext.runWithTenant(100L,
                () -> assertThrows(BusinessException.class, () -> aspect.checkTenant(null, List.of(1L))));
    }

    @Test
    void shouldAllowWhenNoTenantContext() {
        assertDoesNotThrow(() -> aspect.checkTenant(null, List.of(1L)));
    }
}
