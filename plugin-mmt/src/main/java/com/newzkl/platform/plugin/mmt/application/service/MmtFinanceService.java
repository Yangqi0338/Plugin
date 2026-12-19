package com.newzkl.platform.plugin.mmt.application.service;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.newzkl.platform.plugin.mmt.model.req.MmtAlterRecordQuery;
import com.newzkl.platform.plugin.mmt.model.req.MmtPaymentRecordQuery;
import com.newzkl.platform.plugin.mmt.model.req.MmtPurseUserQuery;
import com.newzkl.platform.plugin.mmt.model.req.MmtPurseSummaryReq;
import com.newzkl.platform.plugin.mmt.model.res.MmtAlterRecordRes;
import com.newzkl.platform.plugin.mmt.model.res.MmtPaymentRecordRes;
import com.newzkl.platform.plugin.mmt.model.res.MmtPurseSummaryRes;
import com.newzkl.platform.plugin.mmt.model.res.MmtPurseUserRes;

/**
 * MMT 财务账户查询应用服务
 */
public interface MmtFinanceService {

    /**
     * 查询全量账户钱包科目汇总
     *
     * @param req 汇总查询
     * @return 汇总结果
     */
    MmtPurseSummaryRes purseSummary(MmtPurseSummaryReq req);

    /**
     * 分页查询全量支付记录
     *
     * @param query 查询条件
     * @return 支付记录分页
     */
    Page<MmtPaymentRecordRes> paymentRecords(MmtPaymentRecordQuery query);

    /**
     * 分页查询全量动账记录
     *
     * @param query 查询条件
     * @return 动账记录分页
     */
    Page<MmtAlterRecordRes> alterRecords(MmtAlterRecordQuery query);

    /**
     * 分页查询余额与 CCI币账户用户列表
     *
     * @param query 查询条件
     * @return 用户列表分页
     */
    Page<MmtPurseUserRes> purseUsers(MmtPurseUserQuery query);
}
