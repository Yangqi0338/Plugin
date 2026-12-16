package com.newzkl.platform.plugin.scm.service;

import cn.hutool.core.util.StrUtil;
import com.newzkl.platform.plugin.scm.config.PlatformApiConfig;
import com.newzkl.platform.plugin.scm.event.GoodsMetadataRefreshEvent;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.context.event.EventListener;
import org.springframework.scheduling.annotation.EnableScheduling;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

/** 仅 SCM 装配。通知只触发回查，启动及周期校对补偿漏发。 */
@Slf4j
@Component
@EnableScheduling
@RequiredArgsConstructor
public class PlatformMetadataSync {
    private final PlatformApiConfig config;
    private final PlatformCatalogService catalog;
    private final PlatformFreightTemplateService freight;
    private boolean running;
    private boolean pending;

    @EventListener
    public void onSignal(GoodsMetadataRefreshEvent event) {
        Thread.startVirtualThread(this::reconcile);
    }

    /** 合并同一实例并发收到的信号，校对期间发生的写入在下一轮读取。 */
    @Scheduled(initialDelayString = "${platform.api.metadata-initial-delay-ms:30000}",
            fixedDelayString = "${platform.api.metadata-delay-ms:1800000}")
    public void reconcile() {
        if (StrUtil.hasBlank(config.getAppId(), config.getAppSecret(), config.getBaseUrl())) {
            return;
        }
        synchronized (this) {
            if (running) {
                pending = true;
                return;
            }
            running = true;
        }
        while (true) {
            try {
                catalog.reconcileBrands(catalog.refreshCategories());
            } catch (RuntimeException ex) {
                log.error("平台分类品牌校对失败", ex);
            }
            try {
                freight.reconcile();
            } catch (RuntimeException ex) {
                log.error("平台运费模板校对失败", ex);
            }
            synchronized (this) {
                if (!pending) {
                    running = false;
                    return;
                }
                pending = false;
            }
        }
    }
}
