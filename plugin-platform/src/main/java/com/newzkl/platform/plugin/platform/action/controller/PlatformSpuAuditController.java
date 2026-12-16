package com.newzkl.platform.plugin.platform.action.controller;

import com.newzkl.platform.base.common.core.model.res.PlatformResult;
import com.newzkl.platform.base.common.ddd.action.auth.RoleLimit;
import com.newzkl.platform.base.common.ddd.model.enums.account.AccountEnum;
import com.newzkl.platform.plugin.platform.application.service.PlatformSpuAuditService;
import com.newzkl.platform.plugin.platform.model.req.PlatformSpuAuditPassReq;
import com.newzkl.platform.plugin.platform.model.res.PlatformSpuAuditDetailRes;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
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
@RequestMapping("/platform/spus/platformAudit")
@RequiredArgsConstructor
public class PlatformSpuAuditController {

    private final PlatformSpuAuditService platformSpuAuditService;

    /** 客户商品复审详情，保留原商品 SKU、属性及渠道价。 */
    @GetMapping("/detail")
    public PlatformResult<PlatformSpuAuditDetailRes> detail(@RequestParam("spuId") Long spuId) {
        return PlatformResult.success(platformSpuAuditService.detail(spuId));
    }

    /** 平台复审通过。 */
    @PostMapping("/pass")
    public PlatformResult<Void> pass(@Valid @RequestBody PlatformSpuAuditPassReq request) {
        platformSpuAuditService.pass(request);
        return PlatformResult.success();
    }
}
