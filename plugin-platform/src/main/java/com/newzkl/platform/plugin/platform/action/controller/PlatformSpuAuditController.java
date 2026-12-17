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
 * <p>平台复审仅确定平台销售价和复审结果</p>
 *
 * @author KC
 */
@RoleLimit(client = AccountEnum.Client.ADMIN)
@RestController("platformSpuAuditController")
@RequestMapping("/platform/spus/platformAudit")
@RequiredArgsConstructor
public class PlatformSpuAuditController {

    private final PlatformSpuAuditService platformSpuAuditService;

    /**
     * 查询客户商品复审详情
     *
     * @param spuId 商品 ID
     * @return 商品详情及各规格平台销售价
     */
    @GetMapping("/detail")
    public PlatformResult<PlatformSpuAuditDetailRes> detail(@RequestParam("spuId") Long spuId) {
        return PlatformResult.success(platformSpuAuditService.detail(spuId));
    }

    /**
     * 通过客户商品平台复审
     *
     * @param request 商品及平台定价
     * @return 复审结果
     */
    @PostMapping("/pass")
    public PlatformResult<Void> pass(@Valid @RequestBody PlatformSpuAuditPassReq request) {
        platformSpuAuditService.pass(request);
        return PlatformResult.success();
    }
}
