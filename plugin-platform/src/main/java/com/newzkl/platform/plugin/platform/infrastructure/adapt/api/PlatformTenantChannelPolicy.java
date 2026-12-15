package com.newzkl.platform.plugin.platform.infrastructure.adapt.api;

import com.newzkl.platform.base.biz.tenant.domain.TenantDomain;
import com.newzkl.platform.base.common.ddd.model.auth.TenantChannelPolicy;
import lombok.RequiredArgsConstructor;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.stereotype.Component;

/** 使用租户和渠道的实际关联判断身份，与当前操作员的租户上下文无关。 */
@Component
@RequiredArgsConstructor
public class PlatformTenantChannelPolicy implements TenantChannelPolicy {
    private final ObjectProvider<TenantDomain> tenantDomain;

    @Override
    public boolean isTenantChannel(Long channelId) {
        return channelId != null && tenantDomain.getObject().resolveTenantIdByChannelId(channelId) != null;
    }
}
