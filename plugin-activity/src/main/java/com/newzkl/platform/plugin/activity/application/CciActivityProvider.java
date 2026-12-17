package com.newzkl.platform.plugin.activity.application;

import com.newzkl.platform.plugin.activity.application.service.CciActivityCheckService;
import com.newzkl.platform.plugin.activity.application.service.CciActivityGoodsService;
import com.newzkl.platform.plugin.activity.domain.service.CciActivityDomain;
import com.newzkl.platform.plugin.activity.domain.service.CciActivityOrderRelationDomain;
import com.newzkl.platform.base.biz.market.facade.CciActivityFacade;
import com.newzkl.platform.base.biz.market.facade.model.CciActivitySnapshotRpcVO;
import com.newzkl.platform.base.biz.market.facade.model.CciOrderActivityRpcQuery;
import com.newzkl.platform.base.biz.market.facade.model.CciOrderActivityRpcVO;
import com.newzkl.platform.base.biz.market.facade.model.CciOrderCheckRpcQuery;
import com.newzkl.platform.base.biz.market.facade.model.CciSelfAwardRpcQuery;
import com.newzkl.platform.base.biz.market.facade.model.CciSelfAwardRpcVO;
import com.newzkl.platform.plugin.activity.model.dto.CciActivityOrderRelationDTO;
import com.newzkl.platform.plugin.activity.model.dto.CciAwardAmountDTO;
import com.newzkl.platform.base.common.core.utils.common.TransferUtils;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.util.List;

/**
 * CCI 分销活动对外契约实现（inbound provider）
 *
 * @author noah
 */
@Service
@RequiredArgsConstructor
public class CciActivityProvider implements CciActivityFacade {

    private final CciActivityDomain cciActivityDomain;
    private final CciActivityCheckService cciActivityCheckService;
    private final CciActivityGoodsService cciActivityGoodsService;
    private final CciActivityOrderRelationDomain cciActivityOrderRelationDomain;

    @Override
    public CciActivitySnapshotRpcVO checkAndSnapshot(CciOrderCheckRpcQuery query) {
        // 快照构建单一权威下沉 CciActivityCheckService, RPC 契约与订单创建扩展点共用同一口径
        return cciActivityCheckService.checkAndSnapshot(query.getActivityId(), query.getGoodsIds());
    }

    @Override
    public CciSelfAwardRpcVO selfAward(CciSelfAwardRpcQuery query) {
        CciSelfAwardRpcVO vo = new CciSelfAwardRpcVO();
        vo.setUsable(false);
        // 活动不可用不展示奖励 (对齐活动专区商品卡整组剔除语义)
        if (!cciActivityDomain.checkActivityUsable(query.getActivityId())) {
            return vo;
        }
        // 商品不在活动有效商品集内不展示奖励
        if (!cciActivityDomain.validSpuIds(query.getActivityId()).contains(query.getSpuId())) {
            return vo;
        }
        // 计算口径与活动专区商品卡单一权威一致, 无第一代配置留空
        CciAwardAmountDTO amounts = cciActivityGoodsService.selfAwardAmounts(query.getActivityId(), query.getSellPrice());
        if (amounts == null) {
            return vo;
        }
        vo.setUsable(true);
        vo.setCciAmount(amounts.getCciAmount());
        vo.setCommissionAmount(amounts.getCommissionAmount());
        return vo;
    }

    @Override
    public List<CciOrderActivityRpcVO> listOrderActivity(CciOrderActivityRpcQuery query) {
        List<CciActivityOrderRelationDTO> records = cciActivityOrderRelationDomain.listByOrderIds(query.getOrderIdList());
        return TransferUtils.transfers(records, CciOrderActivityRpcVO.class);
    }
}
