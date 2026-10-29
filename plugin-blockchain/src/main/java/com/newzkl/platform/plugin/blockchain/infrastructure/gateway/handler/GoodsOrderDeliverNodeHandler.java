package com.newzkl.platform.plugin.blockchain.infrastructure.gateway.handler;

import cn.hutool.core.collection.CollUtil;
import cn.hutool.core.util.StrUtil;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.newzkl.platform.base.biz.order.application.service.QueryService;
import com.newzkl.platform.base.biz.order.model.req.query.OrderQuery;
import com.newzkl.platform.base.biz.order.model.vo.OrderRes;
import com.newzkl.platform.base.common.ddd.model.enums.finance.PurseEnum;
import com.newzkl.platform.plugin.blockchain.model.dto.BlockEvidenceDTO;
import com.newzkl.platform.plugin.blockchain.model.enums.EvidenceBizType;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;

import java.util.List;
import java.util.Optional;

/**
 * 物流发货上链节点
 *
 * <p>发货单创建成功事件 (order:delivery), 按负载 outOrderNo 查交易单组装摘要;
 * 事件发布方不区分订单类型, 三类交易单(渠道商选品/c端铺货/运营商礼包)发货均存证</p>
 *
 * <p>无上链成功后置回写: 订单行存证冗余字段归支付节点专用, 本节点存证仅落存证记录表</p>
 *
 * @author noah
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class GoodsOrderDeliverNodeHandler extends AbstractEvidenceNodeHandler {

    /**
     * 存证业务类型
     */
    private static final EvidenceBizType BIZ_TYPE = EvidenceBizType.LOGISTICS_DELIVERY;

    /**
     * 订单查询服务
     */
    private final QueryService orderQueryService;

    @Override
    public String event() {
        return BIZ_TYPE.getEvent();
    }

    @Override
    protected String bizNoField() {
        return "outOrderNo";
    }

    @Override
    protected Optional<BlockEvidenceDTO> assemble(String bizNo) {
        try {
            OrderQuery query = new OrderQuery();
            query.setOutOrderNo(bizNo);
            Page<OrderRes> page = orderQueryService.orderAggVOList(query);
            if (page == null || CollUtil.isEmpty(page.getRecords())) {
                log.warn("交易单据查询为空, 不产生存证记录, outOrderNo : {}", bizNo);
                return Optional.empty();
            }
            OrderRes agg = page.getRecords().get(0);
            BlockEvidenceDTO record = new BlockEvidenceDTO();
            record.setBizType(BIZ_TYPE);
            record.setSummary(StrUtil.format("交易单 {} 已发货", agg.getOrderNo()));
            record.setAccountType(PurseEnum.User.SUPPLIER.getCode());
            record.setAccountId(agg.getSupplierId());
            return Optional.of(record);
        } catch (Exception e) {
            log.warn("交易单据查询失败, 跳过本次存证不阻断发送, outOrderNo : {}", bizNo, e);
            return Optional.empty();
        }
    }
}
