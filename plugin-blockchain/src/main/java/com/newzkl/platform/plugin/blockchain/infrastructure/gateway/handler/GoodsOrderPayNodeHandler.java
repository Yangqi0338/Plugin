package com.newzkl.platform.plugin.blockchain.infrastructure.gateway.handler;

import cn.hutool.core.collection.CollUtil;
import cn.hutool.core.util.StrUtil;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.newzkl.platform.base.biz.order.application.service.QueryService;
import com.newzkl.platform.base.biz.order.model.req.query.OrderQuery;
import com.newzkl.platform.base.biz.order.model.vo.OrderAggVO;
import com.newzkl.platform.plugin.blockchain.model.dto.BlockEvidenceDTO;
import com.newzkl.platform.plugin.blockchain.model.enums.EvidenceBizType;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;

import java.util.List;
import java.util.Optional;

/**
 * 订单支付成功上链节点
 *
 * <p>按 orderId 查交易单组装摘要 (查询服务仅支持按单号取单, 经 orderIdList 过滤取首条)</p>
 *
 * @author noah
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class GoodsOrderPayNodeHandler extends AbstractEvidenceNodeHandler {

    /**
     * 存证业务类型
     */
    private static final EvidenceBizType BIZ_TYPE = EvidenceBizType.ORDER_PAY;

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
        return "orderId";
    }

    @Override
    protected Optional<BlockEvidenceDTO> assemble(String bizNo) {
        try {
            OrderQuery query = new OrderQuery();
            query.setOrderIdList(List.of(Long.parseLong(bizNo)));
            Page<OrderAggVO> page = orderQueryService.orderAggVOList(query);
            if (page == null || CollUtil.isEmpty(page.getRecords())) {
                log.warn("交易单据查询为空, 不产生存证记录, orderId : {}", bizNo);
                return Optional.empty();
            }
            OrderAggVO agg = page.getRecords().get(0);
            BlockEvidenceDTO record = new BlockEvidenceDTO();
            record.setBizType(BIZ_TYPE);
            record.setSummary(StrUtil.format("交易单 {} 支付成功，支付金额 {} 元",
                    agg.getOrderVO().getOrderNo(), agg.getOrderVO().getPayAmount().getAmount().toPlainString()));
            return Optional.of(record);
        } catch (Exception e) {
            log.warn("交易单据查询失败, 跳过本次存证不阻断发送, orderId : {}", bizNo, e);
            return Optional.empty();
        }
    }
}
