package com.newzkl.platform.plugin.bi.domain.service.impl;

import com.newzkl.platform.plugin.bi.domain.adapt.api.MmtHomeCurrentValueApi;
import com.newzkl.platform.plugin.bi.domain.service.MmtHomeTodoDomain;
import com.newzkl.platform.plugin.bi.model.res.admin.MmtHomeTodoRes;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.time.LocalDateTime;

/**
 * MMT 首页待办事项统计领域实现
 */
@Service
@RequiredArgsConstructor
public class MmtHomeTodoDomainImpl implements MmtHomeTodoDomain {

    private final MmtHomeCurrentValueApi currentValueApi;

    @Override
    public MmtHomeTodoRes todo(LocalDateTime now) {
        MmtHomeTodoRes res = new MmtHomeTodoRes();
        res.setWaitDeliveryCount(currentValueApi.waitDeliveryOrderCount());
        res.setOverdueCount(currentValueApi.overdueOrderCount(now));
        res.setRefundingOrderCount(currentValueApi.refundingOrderCount());
        res.setSoldOutCount(currentValueApi.soldOutGoodsCount());
        res.setPendingViolationCount(0);
        res.setPendingEntryAuditCount(0);
        return res;
    }
}
