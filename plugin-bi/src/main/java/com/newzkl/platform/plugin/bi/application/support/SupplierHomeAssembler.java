package com.newzkl.platform.plugin.bi.application.support;

import com.newzkl.platform.base.common.core.model.exception.ThrowsException;
import com.newzkl.platform.base.common.core.model.exception.BaseErrorCode;
import com.newzkl.platform.base.common.core.model.exception.PlatformException;
import com.newzkl.platform.base.common.core.utils.common.TransferUtils;
import com.newzkl.platform.plugin.bi.domain.adapt.api.SupplierGoodsApi;
import com.newzkl.platform.plugin.bi.domain.service.SupplierStatDomain;
import com.newzkl.platform.plugin.bi.model.query.SupplierHomeQuery;
import com.newzkl.platform.plugin.bi.model.res.supplier.HomeOverviewRes;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

/**
 * 供应商首页数据组装器
 */
@Component
@RequiredArgsConstructor
public class SupplierHomeAssembler {

    private final SupplierStatDomain supplierStatDomain;
    private final SupplierGoodsApi supplierGoodsApi;

    /**
     * 查询并组装供应商首页数据
     *
     * @param accountId 非空供应商账号
     * @return 首页数据
     */
    public HomeOverviewRes assemble(Long accountId) {
        requireAccountId(accountId);
        SupplierHomeQuery query = new SupplierHomeQuery();
        query.setUserId(accountId);
        return assemble(accountId, supplierStatDomain.home(query));
    }

    /**
     * 为供应商首页补充当前待审核商品数量
     *
     * @param accountId 非空供应商账号
     * @param overview 首页基础统计
     * @return 独立的首页响应
     */
    public HomeOverviewRes assemble(Long accountId, HomeOverviewRes overview) {
        requireAccountId(accountId);
        HomeOverviewRes result = TransferUtils.transfer(overview, HomeOverviewRes::new);
        result.setPendingAuditCount(Math.toIntExact(supplierGoodsApi.countPendingAudit(accountId)));
        return result;
    }

    private void requireAccountId(Long accountId) {
        ThrowsException.isNull(accountId, BaseErrorCode.PARAM, "供应商账号不能为空");
    }
}
