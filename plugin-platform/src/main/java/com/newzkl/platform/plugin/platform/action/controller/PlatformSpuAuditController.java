package com.newzkl.platform.plugin.platform.action.controller;

import com.newzkl.platform.plugin.openapi.platform.constant.OpenapiConstants;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.newzkl.platform.base.common.core.model.res.PlatformResult;
import com.newzkl.platform.base.common.ddd.action.auth.RoleLimit;
import com.newzkl.platform.base.common.ddd.model.enums.account.AccountEnum;
import com.newzkl.platform.plugin.platform.application.service.PlatformSpuAuditService;
import com.newzkl.platform.plugin.platform.model.req.PlatformSpuAuditPageReq;
import com.newzkl.platform.plugin.platform.model.req.PlatformSpuAuditPassReq;
import com.newzkl.platform.plugin.platform.model.req.PlatformSpuAuditRejectReq;
import com.newzkl.platform.plugin.platform.model.res.PlatformSpuAuditRes;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/**
 * 平台 SPU 审核接口
 *
 * <p>平台复审与租户初审分离，复审不触发初审的商品位变更。</p>
 *
 * @author KC
 */
@RoleLimit(client = AccountEnum.Client.ADMIN)
@RestController("platformSpuAuditController")
@RequestMapping(OpenapiConstants.API_BASE_PATH + "/platform/spus/platformAudit")
@RequiredArgsConstructor
public class PlatformSpuAuditController {

    private final PlatformSpuAuditService platformSpuAuditService;

    /**
     * 平台待审核 SPU 分页
     *
     * @param request 分页条件
     * @return 待审核分页
     */
    @PostMapping("/page")
    public PlatformResult<Page<PlatformSpuAuditRes>> page(@Valid @RequestBody PlatformSpuAuditPageReq request) {
        return PlatformResult.success(
                platformSpuAuditService.pendingPage(request));
    }

    /** 平台复审通过。 */
    @PostMapping("/pass")
    public PlatformResult<Void> pass(@Valid @RequestBody PlatformSpuAuditPassReq request) {
        platformSpuAuditService.pass(request);
        return PlatformResult.success();
    }

    /** 平台复审拒绝。 */
    @PostMapping("/reject")
    public PlatformResult<Void> reject(@Valid @RequestBody PlatformSpuAuditRejectReq request) {
        platformSpuAuditService.reject(request);
        return PlatformResult.success();
    }
}
