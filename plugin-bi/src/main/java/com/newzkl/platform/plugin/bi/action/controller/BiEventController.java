package com.newzkl.platform.plugin.bi.action.controller;

import com.newzkl.platform.base.common.core.model.res.PlatformResult;
import com.newzkl.platform.base.common.ddd.action.auth.RoleLimit;
import com.newzkl.platform.base.common.ddd.model.enums.account.AccountEnum;
import com.newzkl.platform.plugin.bi.application.service.BiEventReportService;
import com.newzkl.platform.plugin.bi.model.req.BiEventReportReq;
import lombok.RequiredArgsConstructor;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/**
 * 通用 BI 事件控制器
 */
@RestController("biEventController")
@RequestMapping("/bi/event")
@RequiredArgsConstructor
@RoleLimit(client = {AccountEnum.Client.USER})
public class BiEventController {

    private final BiEventReportService biEventReportService;

    /**
     * 客户端事件上报
     *
     * @param req 商品主键与事件类型
     * @return 成功返回空
     */
    @PostMapping("/report")
    public PlatformResult<Void> report(@Validated @RequestBody BiEventReportReq req) {
        biEventReportService.report(req);
        return PlatformResult.success();
    }
}
