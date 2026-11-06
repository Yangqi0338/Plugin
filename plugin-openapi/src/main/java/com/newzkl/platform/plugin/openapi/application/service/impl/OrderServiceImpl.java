package com.newzkl.platform.plugin.openapi.application.service.impl;

import cn.hutool.json.JSONUtil;
import com.alibaba.fastjson.JSON;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.newzkl.platform.base.biz.account.facade.AccountFacade;
import com.newzkl.platform.base.biz.account.facade.model.AccountRpcQuery;
import com.newzkl.platform.base.biz.order.facade.model.api.order.ApiOrderAggVO;
import com.newzkl.platform.base.biz.order.facade.model.api.order.ApiOrderConfirmReq;
import com.newzkl.platform.base.biz.order.facade.model.api.order.ApiOrderFreightReq;
import com.newzkl.platform.base.biz.order.facade.model.api.order.ApiOrderReq;
import com.newzkl.platform.base.biz.order.facade.model.api.order.ApiOrderRes;
import com.newzkl.platform.base.biz.order.facade.model.api.order.ApiOrderSubmitReq;
import com.newzkl.platform.base.biz.order.facade.model.api.order.ApiOrderVO;
import com.newzkl.platform.base.biz.order.facade.model.order.OrderStateVO;
import com.newzkl.platform.base.common.core.model.constants.TokenConstants;
import com.newzkl.platform.base.common.core.utils.common.TransferUtils;
import com.newzkl.platform.base.common.core.utils.spring.SecurityContextHolder;
import com.newzkl.platform.base.common.ddd.facade.AccountRpcVO;
import com.newzkl.platform.base.common.ddd.model.enums.account.AccountEnum;
import com.newzkl.platform.base.common.ddd.model.vo.AccountInfo;
import com.newzkl.platform.plugin.openapi.application.service.IOrderService;
import com.newzkl.platform.plugin.openapi.domain.adapt.api.OrderApi;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * 交易
 *
 * @author muc_fang
 */
@Service("openApiOrderService")
@RequiredArgsConstructor
public class OrderServiceImpl implements IOrderService {

    private final OrderApi orderApi;
    private final AccountFacade accountFacade;

    @Override
    public ApiOrderRes submit(Long accountId, ApiOrderSubmitReq orderReq) {
        // 查询真实账户信息并设置到 SecurityContextHolder（OrderDomainImpl.fillOrderContext 需要）
        AccountRpcQuery query = new AccountRpcQuery();
        query.setAccountId(accountId);
        query.setClient(AccountEnum.Client.CHANNEL);
        AccountRpcVO account = accountFacade.accountInfo(query);

        if (account != null) {
            AccountInfo accountInfo = TransferUtils.transfer(account, AccountInfo.class);
            SecurityContextHolder.set(TokenConstants.DETAILS_INFO, JSONUtil.toJsonStr(accountInfo));
        }

        return orderApi.submit(accountId, orderReq);
    }

    @Override
    public Page<ApiOrderVO> list(Long accountId, ApiOrderReq spuOrderQuery) {
        return orderApi.list(accountId, spuOrderQuery);
    }

    @Override
    public ApiOrderAggVO detail(Long accountId, String outOrderNo) {
        return orderApi.detail(accountId, outOrderNo);
    }

    @Override
    public void confirm(Long accountId, ApiOrderConfirmReq confirmReq) {
        orderApi.confirm(accountId, confirmReq);
    }

    @Override
    public Long freight(Long accountId, ApiOrderFreightReq orderReq) {
        return orderApi.freight(accountId, orderReq);
    }

    @Override
    public List<OrderStateVO> orderState(Long accountId, List<String> outOrderNoList) {
        return orderApi.orderState(accountId, outOrderNoList);
    }
}
