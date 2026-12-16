package com.newzkl.platform.plugin.platform.infrastructure.aop;

import com.alibaba.fastjson2.JSON;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.newzkl.platform.base.biz.tenant.domain.context.TenantContext;
import com.newzkl.platform.base.biz.tenant.infrastructure.dao.TenantDAO;
import com.newzkl.platform.base.biz.tenant.infrastructure.entity.TenantDO;
import com.newzkl.platform.plugin.openapi.application.mq.DeveloperNotifySender;
import com.newzkl.platform.plugin.openapi.model.paths.OpenApiPaths.ScmNotify;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.aspectj.lang.annotation.AfterReturning;
import org.aspectj.lang.annotation.Aspect;
import org.springframework.stereotype.Component;
import org.springframework.transaction.support.TransactionSynchronization;
import org.springframework.transaction.support.TransactionSynchronizationManager;

import java.util.Map;

/** 监听 P 侧商品基础数据写入，同一事务合并为一次无数据刷新通知。 */
@Aspect
@Component
@Slf4j
@RequiredArgsConstructor
public class GoodsMetadataNotifyAspect {
    private static final String SIGNAL = JSON.toJSONString(Map.of("eventType", ScmNotify.GOODS_METADATA_REFRESH));
    private final TenantDAO tenants;
    private final DeveloperNotifySender sender;

    @AfterReturning("""
            (target(com.newzkl.platform.base.biz.goods.domain.spu.repository.SpuCategoryRepository)
                && (execution(* categorySave(..)) || execution(* categoryEdit(..)) || execution(* categoryDelete(..))))
            || (target(com.newzkl.platform.base.biz.goods.domain.brand.repository.BrandRepository)
                && (execution(* brandSave(..)) || execution(* brandEdit(..)) || execution(* brandDelete(..))))
            || (target(com.newzkl.platform.base.biz.order.domain.freight.repository.FreightTemplateRepository)
                && (execution(* save(..)) || execution(* update(..)) || execution(* deleteByIds(..))))
            """)
    public void afterWrite() {
        if (!TransactionSynchronizationManager.isSynchronizationActive()) {
            dispatch();
            return;
        }
        if (TransactionSynchronizationManager.getSynchronizations().stream().noneMatch(RefreshAfterCommit.class::isInstance)) {
            TransactionSynchronizationManager.registerSynchronization(new RefreshAfterCommit());
        }
    }

    private class RefreshAfterCommit implements TransactionSynchronization {
        @Override
        public void afterCommit() {
            dispatch();
        }
    }

    // 独立线程避免 HTTP 回调阻塞提交，失败记录不复用已提交事务的连接。
    private void dispatch() {
        Thread.startVirtualThread(() -> {
            try {
                TenantContext.runIgnore(() -> tenants.selectList(new LambdaQueryWrapper<>(TenantDO.class)
                                .select(TenantDO::getChannelId).eq(TenantDO::getDelFlag, 0).isNotNull(TenantDO::getChannelId))
                        .stream().map(TenantDO::getChannelId).filter(id -> id != null && id > 0)
                        .distinct().forEach(this::notifyChannel));
            } catch (RuntimeException exception) {
                log.error("商品基础数据刷新通知查询租户失败", exception);
            }
        });
    }

    private void notifyChannel(Long channelId) {
        try {
            sender.send(channelId, SIGNAL);
        } catch (RuntimeException exception) {
            log.error("商品基础数据刷新通知失败 channelId={}", channelId, exception);
        }
    }
}
