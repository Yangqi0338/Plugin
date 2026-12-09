package com.newzkl.platform.plugin.platform.infrastructure.adapt.api;

import cn.hutool.core.util.StrUtil;
import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import com.newzkl.platform.base.biz.account.facade.ChannelFacade;
import com.newzkl.platform.base.biz.tenant.domain.adapt.api.TenantChannelApi;
import com.newzkl.platform.base.biz.tenant.model.dto.TenantChannelDTO;
import com.newzkl.platform.base.common.core.model.exception.BaseErrorCode;
import com.newzkl.platform.base.common.core.model.exception.ThrowsException;
import com.newzkl.platform.plugin.openapi.domain.IDeveloperDomain;
import com.newzkl.platform.plugin.openapi.model.vo.DeveloperRes;
import com.newzkl.platform.plugin.platform.infrastructure.dao.PlatformChannelDAO;
import com.newzkl.platform.plugin.platform.infrastructure.entity.PlatformChannelDO;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

/**
 * 复用总平台的渠道开户流程建立租户关联
 */
@Component
@RequiredArgsConstructor
public class TenantChannelApiImpl implements TenantChannelApi {

    private final ChannelFacade channelFacade;
    private final IDeveloperDomain developerDomain;
    private final PlatformChannelDAO platformChannelDAO;

    @Override
    public TenantChannelDTO create(Long tenantId, String phone, String name) {
        Long channelId = channelFacade.createChannelAccount(phone, name);
        DeveloperRes developer = developerDomain.developerVOByAccountId(channelId);
        ThrowsException.isTrue(developer == null || developer.getId() == null
                        || !channelId.equals(developer.getAccountId())
                        || StrUtil.hasBlank(developer.getAppId(), developer.getSecret()),
                BaseErrorCode.PARAM, "渠道开发者凭证缺失或与渠道账号不匹配");

        int updated = platformChannelDAO.update(null, Wrappers.lambdaUpdate(PlatformChannelDO.class)
                .eq(PlatformChannelDO::getId, channelId)
                .set(PlatformChannelDO::getTenantId, tenantId));
        ThrowsException.isTrue(updated != 1, BaseErrorCode.NODATA, "租户渠道商");
        return new TenantChannelDTO(channelId, developer.getId(), developer.getAppId(), developer.getSecret());
    }
}
