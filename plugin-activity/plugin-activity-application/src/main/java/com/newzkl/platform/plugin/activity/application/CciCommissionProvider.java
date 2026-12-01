package com.newzkl.platform.plugin.activity.application;

import com.newzkl.platform.plugin.activity.domain.service.CciCommissionDomain;
import com.newzkl.platform.base.biz.market.facade.CciCommissionFacade;
import com.newzkl.platform.base.biz.market.facade.model.CciCommissionEnteredRpcQuery;
import com.newzkl.platform.base.biz.market.facade.model.CciCommissionEnteredRpcVO;
import com.newzkl.platform.base.biz.market.facade.model.CciCommissionGrantRpcReq;
import com.newzkl.platform.base.biz.market.facade.model.CciCommissionSumRpcQuery;
import com.newzkl.platform.plugin.activity.model.dto.CciCommissionEnteredSumDTO;
import com.newzkl.platform.base.common.core.model.exception.BaseErrorCode;
import com.newzkl.platform.base.common.core.model.exception.ThrowsException;
import com.newzkl.platform.base.common.core.model.money.Money;
import com.newzkl.platform.base.common.ddd.model.enums.finance.PurseEnum;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.util.List;
import java.util.stream.Collectors;

/**
 * CCI 分佣记录对外契约实现 (inbound provider)
 *
 * @author noah
 */
@Service
@RequiredArgsConstructor
public class CciCommissionProvider implements CciCommissionFacade {

    private final CciCommissionDomain cciCommissionDomain;

    @Override
    public int grantCommissions(CciCommissionGrantRpcReq req) {
        ThrowsException.isTrue(req == null || req.getOrderId() == null, BaseErrorCode.PARAM, "订单ID不能为空");
        return cciCommissionDomain.grantCommissions(req.getOrderId());
    }

    @Override
    public Money sumPendingCommission(CciCommissionSumRpcQuery query) {
        PurseEnum.Type purseType = PurseEnum.Type.findByType(query.getPurseType());
        ThrowsException.isTrue(purseType == null, BaseErrorCode.PARAM, "钱包科目不存在:{}", query.getPurseType());
        return cciCommissionDomain.sumPendingCommission(purseType, query.getAccountId());
    }

    @Override
    public List<CciCommissionEnteredRpcVO> listEnteredCommission(CciCommissionEnteredRpcQuery query) {
        PurseEnum.Type purseType = PurseEnum.Type.findByType(query.getPurseType());
        ThrowsException.isTrue(purseType == null, BaseErrorCode.PARAM, "钱包科目不存在:{}", query.getPurseType());
        List<CciCommissionEnteredSumDTO> sums = cciCommissionDomain.listEnteredCommission(purseType, query.getAccountIdList());
        return sums.stream().map(sum -> {
            CciCommissionEnteredRpcVO vo = new CciCommissionEnteredRpcVO();
            vo.setAccountId(sum.getAccountId());
            vo.setAmount(sum.getAmount());
            return vo;
        }).collect(Collectors.toList());
    }
}
