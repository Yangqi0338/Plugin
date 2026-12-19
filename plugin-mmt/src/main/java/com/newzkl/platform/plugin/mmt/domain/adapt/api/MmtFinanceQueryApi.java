package com.newzkl.platform.plugin.mmt.domain.adapt.api;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.newzkl.platform.base.common.ddd.model.enums.finance.PurseEnum;
import com.newzkl.platform.plugin.mmt.model.dto.MmtAlterRecordDTO;
import com.newzkl.platform.plugin.mmt.model.dto.MmtPaymentRecordDTO;
import com.newzkl.platform.plugin.mmt.model.dto.MmtPurseAggregateDTO;
import com.newzkl.platform.plugin.mmt.model.dto.MmtPurseUserDTO;
import com.newzkl.platform.plugin.mmt.model.req.MmtAlterRecordQuery;
import com.newzkl.platform.plugin.mmt.model.req.MmtPaymentRecordQuery;
import com.newzkl.platform.plugin.mmt.model.req.MmtPurseUserQuery;

/**
 * MMT 财务账户查询出站端口
 */
public interface MmtFinanceQueryApi {

    /**
     * 查询全量账户钱包科目汇总
     *
     * @param purseType 钱包科目
     * @return 聚合结果
     */
    MmtPurseAggregateDTO queryPurseAggregate(PurseEnum.Type purseType);

    /**
     * 分页查询全量支付记录
     *
     * @param query 查询条件
     * @return 支付记录分页
     */
    Page<MmtPaymentRecordDTO> queryPaymentRecords(MmtPaymentRecordQuery query);

    /**
     * 分页查询全量动账记录
     *
     * @param query 查询条件
     * @return 动账记录分页
     */
    Page<MmtAlterRecordDTO> queryAlterRecords(MmtAlterRecordQuery query);

    /**
     * 分页查询余额与 CCI币账户用户列表
     *
     * @param query 查询条件
     * @return 用户列表分页
     */
    Page<MmtPurseUserDTO> queryPurseUsers(MmtPurseUserQuery query);
}
