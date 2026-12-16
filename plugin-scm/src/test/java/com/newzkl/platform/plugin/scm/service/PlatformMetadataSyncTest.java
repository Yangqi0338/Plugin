package com.newzkl.platform.plugin.scm.service;

import com.newzkl.platform.plugin.scm.config.PlatformApiConfig;
import com.newzkl.platform.plugin.scm.event.GoodsMetadataRefreshEvent;
import org.junit.jupiter.api.Test;
import java.util.Set;
import static org.mockito.Mockito.*;

class PlatformMetadataSyncTest {
    @Test
    void signalRechecksCatalogAndTemplatesAndIsolatesFailures() {
        var catalog = mock(PlatformCatalogService.class);
        var freight = mock(PlatformFreightTemplateService.class);
        var config = new PlatformApiConfig();
        var sync = new PlatformMetadataSync(config, catalog, freight);
        sync.reconcile();
        verifyNoInteractions(catalog, freight);
        config.setAppId("test");
        config.setAppSecret("test");
        when(catalog.refreshCategories()).thenThrow(new IllegalStateException()).thenReturn(Set.of(7L));
        sync.reconcile();
        verify(freight).reconcile();
        sync.onSignal(new GoodsMetadataRefreshEvent());
        verify(catalog, timeout(3000)).reconcileBrands(Set.of(7L));
        verify(freight, timeout(3000).times(2)).reconcile();
    }
}
