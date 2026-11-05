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

import java.time.LocalDateTime;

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
        Long visitorId = SecurityUtils.getAccountId();
        ThrowsException.isNull(visitorId, BaseErrorCode.PARAM, "上报缺少登录会员");
        clientEventDomain.report(req.getEventType(), req.getSpuId(), visitorId, LocalDateTime.now());
    }
}
