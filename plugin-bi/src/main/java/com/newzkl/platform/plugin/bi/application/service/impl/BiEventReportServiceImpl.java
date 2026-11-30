package com.newzkl.platform.plugin.bi.application.service.impl;

import com.newzkl.platform.base.common.core.model.exception.BaseErrorCode;
import com.newzkl.platform.base.common.core.model.exception.ThrowsException;
import com.newzkl.platform.base.common.ddd.model.auth.SecurityUtils;
import com.newzkl.platform.plugin.bi.application.service.BiEventReportService;
import com.newzkl.platform.plugin.bi.domain.service.BiClientEventDomain;
import com.newzkl.platform.plugin.bi.model.req.BiEventReportReq;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

/**
 * 客户端 BI 事件上报应用服务实现: 登录会员注入
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class BiEventReportServiceImpl implements BiEventReportService {

    private final BiClientEventDomain clientEventDomain;

    @Override
    public void report(BiEventReportReq req) {
        // 开放接口到非登录接口。暂无游客业务，直接返回
        Long visitorId = SecurityUtils.getAccountIdOrNull();
        if (visitorId == null) return;
        clientEventDomain.report(req);
    }
}
