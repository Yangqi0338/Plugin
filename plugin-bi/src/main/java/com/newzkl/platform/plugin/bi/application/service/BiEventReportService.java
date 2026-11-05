package com.newzkl.platform.plugin.bi.application.service;

import com.newzkl.platform.plugin.bi.model.req.BiEventReportReq;

/**
 * 客户端 BI 事件上报应用服务
 */
public interface BiEventReportService {

    /**
     * 上报客户端事件
     *
     * @param req 商品与事件类型
     */
    void report(BiEventReportReq req);
}
