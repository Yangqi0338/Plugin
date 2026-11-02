package com.newzkl.platform.plugin.blockchain.infrastructure.gateway.handler;

import cn.hutool.core.collection.CollUtil;
import cn.hutool.core.util.StrUtil;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.newzkl.platform.base.biz.order.application.service.QueryService;
import com.newzkl.platform.base.biz.order.domain.adapt.repository.OrderRepository;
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
 * 订单支付成功上链节点
 *
 * <p>按 orderId 查交易单组装摘要 (查询服务仅支持按单号取单, 经 orderIdList 过滤取首条);
 * 按 bizType 声明的上链角色逐角色出记录 (供应商/渠道商/客户);
 * 上链成功后置把存证三字段(evidenceState/evidenceNo/chainTxHash)冗余回订单行;
 * 订单写入幂等, 重试安全</p>
 *
 * @author noah
 */
@Slf4j
@Component
public class OrderPayNodeHandler extends AbstractEvidenceNodeHandler {
    /**
     * 订单查询服务
     */
    private final QueryService orderQueryService;

    /**
     * 订单仓储端口 (存证后置回写)
     */
    private final OrderRepository orderRepository;

    public OrderPayNodeHandler(QueryService orderQueryService, OrderRepository orderRepository) {
        super(BizType.ORDER_PAY, "orderId");
        this.orderQueryService = orderQueryService;
        this.orderRepository = orderRepository;
    }

    @Override
    protected List<BlockEvidenceDTO> assemble(String bizNo) {
        OrderQuery query = new OrderQuery();
        query.setOrderIdList(List.of(Long.parseLong(bizNo)));
        Page<OrderRes> page = orderQueryService.orderAggVOList(query);
        OrderRes order = page == null || CollUtil.isEmpty(page.getRecords()) ? null : page.getRecords().get(0);
        if (order == null) {
            log.warn("业务单据查询为空, 不产生存证记录, event : {}, orderId : {}", event(), bizNo);
            return List.of();
        }
        String summary = StrUtil.format("交易单 {} 支付成功，支付金额 {} 元", order.getOrderNo(), order.getAmount().getPayAmount());
        List<BlockEvidenceDTO> records = new ArrayList<>();
        for (PurseEnum.User role : bizType().getChainRoles()) {
            Long accountId = accountIdOf(order, role);
            if (accountId == null) {
                log.info("角色归属缺失, 跳过该角色存证, event : {}, role : {}, orderId : {}", event(), role, bizNo);
                continue;
            }
            records.add(newRecord(role, accountId, summary));
        }
        return records;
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

    /**
     * 上链成功后置: 存证三字段冗余回订单行 (bizNo 即订单主键)
     */
    @Override
    public void onChainSuccess(BlockEvidenceDTO record) {
        orderRepository.markEvidence(Long.valueOf(record.getBizNo()),
                record.getEvidenceState(),
                record.getEvidenceNo(),
                record.getChainTxHash());
    }
}
