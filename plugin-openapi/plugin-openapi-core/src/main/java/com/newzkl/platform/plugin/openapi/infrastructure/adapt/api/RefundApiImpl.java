package com.newzkl.platform.plugin.openapi.infrastructure.adapt.api;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.newzkl.platform.base.biz.order.facade.RefundFacade;
import com.newzkl.platform.base.biz.order.facade.model.api.refund.ApiFreightAddressReq;
import com.newzkl.platform.base.biz.order.facade.model.api.refund.ApiRefundDetailRpcQuery;
import com.newzkl.platform.base.biz.order.facade.model.api.refund.ApiRefundFreightAddressRpcQuery;
import com.newzkl.platform.base.biz.order.facade.model.api.refund.ApiRefundRes;
import com.newzkl.platform.base.biz.order.facade.model.api.refund.ApiRefundFreightAddressVO;
import com.newzkl.platform.base.biz.order.facade.model.api.refund.ApiRefundFreightReq;
import com.newzkl.platform.base.biz.order.facade.model.api.refund.ApiRefundFreightRpcReq;
import com.newzkl.platform.base.biz.order.facade.model.api.refund.ApiRefundListRpcQuery;
import com.newzkl.platform.base.biz.order.facade.model.api.refund.ApiRefundReq;
import com.newzkl.platform.base.biz.order.facade.model.api.refund.ApiRefundStateRpcQuery;
import com.newzkl.platform.base.biz.order.facade.model.api.refund.ApiRefundStateVO;
import com.newzkl.platform.base.biz.order.facade.model.api.refund.ApiRefundStopRpcReq;
import com.newzkl.platform.base.biz.order.facade.model.api.refund.ApiRefundSubmitReq;
import com.newzkl.platform.base.biz.order.facade.model.api.refund.ApiRefundSubmitRpcReq;
import com.newzkl.platform.base.biz.order.facade.model.api.refund.ApiRefundVO;
import com.newzkl.platform.base.common.ddd.infrastructure.rpc.RpcReference;
import com.newzkl.platform.plugin.openapi.domain.adapt.api.RefundApi;
import org.springframework.stereotype.Component;

import java.util.List;

/**
 * 售后跨域出站端口实现
 *
 * <p>直调 Base biz-order {@code IRefundFacade}; 分页返回由 mybatis-plus
 * {@code Page} 转对外 {@code ApiPage}</p>
 *
 * @author KC
 */
@Component("openApiRefundApi")
public class RefundApiImpl implements RefundApi {

    @RpcReference
    private RefundFacade refundFacade;

    @Override
    public Long submit(Long accountId, ApiRefundSubmitReq refundSubmitReq) {
        return refundFacade.apiSubmit(ApiRefundSubmitRpcReq.of(accountId, refundSubmitReq));
    }

    @Override
    public void stop(Long accountId, Long refundId) {
        refundFacade.apiStop(ApiRefundStopRpcReq.of(accountId, refundId));
    }

    @Override
    public void submitFreight(Long accountId, ApiRefundFreightReq refundFreightReq) {
        refundFacade.apiSubmitFreight(ApiRefundFreightRpcReq.of(accountId, refundFreightReq));
    }

    @Override
    public ApiRefundFreightAddressVO freightAddress(Long accountId, ApiFreightAddressReq refundAddressInfoReq) {
        return refundFacade.apiFreightAddress(ApiRefundFreightAddressRpcQuery.of(accountId, refundAddressInfoReq));
    }

    @Override
    public List<ApiRefundStateVO> refundState(Long accountId, List<Long> refundIdList) {
        return refundFacade.apiRefundState(ApiRefundStateRpcQuery.of(accountId, refundIdList));
    }

    @Override
    public Page<ApiRefundVO> list(Long accountId, ApiRefundReq apiRefundReq) {
        return refundFacade.apiList(ApiRefundListRpcQuery.of(accountId, apiRefundReq));
    }

    @Override
    public ApiRefundRes detail(Long accountId, Long refundId) {
        return refundFacade.apiDetail(ApiRefundDetailRpcQuery.of(accountId, refundId));
    }
}
