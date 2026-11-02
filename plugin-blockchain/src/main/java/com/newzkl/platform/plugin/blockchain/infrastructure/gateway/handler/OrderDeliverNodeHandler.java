package com.newzkl.platform.plugin.blockchain.infrastructure.gateway.handler;

import cn.hutool.core.collection.CollUtil;
import cn.hutool.core.util.StrUtil;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.newzkl.platform.base.biz.order.application.service.QueryService;
import com.newzkl.platform.base.biz.order.model.req.query.OrderQuery;
import com.newzkl.platform.base.biz.order.model.vo.OrderRes;
import com.newzkl.platform.plugin.blockchain.model.dto.BlockEvidenceDTO;
import com.newzkl.platform.base.common.ddd.model.enums.blockchain.BlockchainEnum.BizType;
import com.newzkl.platform.base.common.ddd.model.enums.finance.PurseEnum;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;

import java.util.ArrayList;
import java.util.List;

/**
 * 物流发货上链节点
 *
 * @author noah
 */
@Slf4j
@Component
public class OrderDeliverNodeHandler extends AbstractEvidenceNodeHandler {
    /**
     * 订单查询服务
     */
    private final QueryService orderQueryService;

    public OrderDeliverNodeHandler(QueryService orderQueryService) {
        super(BizType.LOGISTICS_DELIVERY, "outOrderNo");
        this.orderQueryService = orderQueryService;
    }

    @Override
    protected List<BlockEvidenceDTO> assemble(String bizNo) {
        OrderRes order = queryOrder(bizNo);
        if (order == null) {
            log.warn("业务单据查询为空, 不产生存证记录, event : {}, outOrderNo : {}", event(), bizNo);
            return List.of();
        }
        String summary = StrUtil.format("交易单 {} 已发货", order.getOrderNo());
        List<BlockEvidenceDTO> records = new ArrayList<>();
        for (PurseEnum.User role : bizType().getChainRoles()) {
            Long accountId = accountIdOf(order, role);
            if (accountId == null) {
                log.info("角色归属缺失, 跳过该角色存证, event : {}, role : {}, outOrderNo : {}", event(), role, bizNo);
                continue;
            }

            records.add(newRecord(role, accountId, summary));
        }
        
        return records;
    }

    /**
     * 按外部单号查交易单 (未命中返回 null)
     */
    private OrderRes queryOrder(String bizNo) {
        OrderQuery query = new OrderQuery();
        query.setOutOrderNo(bizNo);
        Page<OrderRes> page = orderQueryService.orderAggVOList(query);
        return page == null || CollUtil.isEmpty(page.getRecords()) ? null : page.getRecords().get(0);
    }

    /**
     * 角色归属定位: 供应商/渠道商/客户按交易单各归属字段 (缺归属返回 null 由 assemble 跳过)
     */
    private Long accountIdOf(OrderRes order, PurseEnum.User role) {
        return switch (role) {
            case SUPPLIER -> order.getSupplierId();
            case CHANNEL, MMT_CHANNEL -> order.getChannelId();
            case MEMBER -> order.getMemberId();
        };
    }
}
