package com.newzkl.platform.plugin.bi.domain.service;

import com.newzkl.platform.plugin.bi.model.req.BiEventReportReq;

/**
 * 客户端 BI 事件领域服务
 *
 * <p>客户端上报事件按事件类型分流:
 * DWS 策略直写宽表, Redis 策略写缓冲后由定时任务刷库, 不新增 MQ 链路。</p>
 */
public interface BiClientEventDomain {

    /**
     * 上报客户端事件
     *
     * @param req 上报请求, userId 由调用方从登录态注入
     */
    void report(BiEventReportReq req);
}
