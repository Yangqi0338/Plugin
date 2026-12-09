package com.newzkl.platform.plugin.platform.infrastructure.tenant;

import com.newzkl.platform.base.biz.tenant.action.config.TenantTableRegistry;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * 平台租户表注册测试
 *
 * @author KC
 */
class PlatformTenantTableRegistryTest {

    @Test
    void registersPlatformTenantTables() {
        TenantTableRegistry registry = new TenantTableRegistry("com.newzkl.platform");

        assertTrue(registry.isTenantTable("supplier"));
        assertTrue(registry.isTenantTable("spu"));
        assertFalse(registry.isTenantTable("channel"));
    }
}
