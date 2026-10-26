package com.newzkl.platform.plugin.blockchain.infrastructure.gateway.handler;

import cn.hutool.core.collection.CollUtil;
import cn.hutool.core.util.StrUtil;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.newzkl.platform.base.biz.order.application.service.QueryService;
import com.newzkl.platform.base.biz.order.domain.adapt.repository.OrderRepository;
import com.newzkl.platform.base.biz.order.model.req.query.OrderQuery;
import com.newzkl.platform.base.biz.order.model.vo.OrderRes;
import com.newzkl.platform.base.common.ddd.model.enums.account.AccountEnum;
import com.newzkl.platform.base.common.ddd.model.enums.finance.PurseEnum;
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
 * <p>按 orderId 查交易单组装摘要 (查询服务仅支持按单号取单, 经 orderIdList 过滤取首条);
 * 上链成功后置把存证三字段(evidenceState/evidenceNo/chainTxHash)冗余回订单行,
 * 与存证记录置 SUCCESS 同事务, 失败整体回滚由任务重试, 订单写入幂等(at-least-once)</p>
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

    /**
     * 订单仓储端口 (存证后置回写)
     */
    private final OrderRepository orderRepository;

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
            Page<OrderRes> page = orderQueryService.orderAggVOList(query);
            if (page == null || CollUtil.isEmpty(page.getRecords())) {
                log.warn("交易单据查询为空, 不产生存证记录, orderId : {}", bizNo);
                return Optional.empty();
            }
            OrderRes agg = page.getRecords().get(0);
            BlockEvidenceDTO record = new BlockEvidenceDTO();
            record.setBizType(BIZ_TYPE);
            record.setSummary(StrUtil.format("交易单 {} 支付成功，支付金额 {} 元",
                    agg.getOrderNo(), agg.getAmount().getPayAmount()));
            record.setAccountType(PurseEnum.User.SUPPLIER.getCode());
            record.setAccountId(agg.getSupplierId());
            return Optional.of(record);
        } catch (Exception e) {
            log.warn("交易单据查询失败, 跳过本次存证不阻断发送, orderId : {}", bizNo, e);
            return Optional.empty();
        }
    }
    /**
     * 上链成功后置: 存证三字段冗余回订单行 (bizNo 即订单主键)
     *
     * <p>与存证记录置 SUCCESS 同事务, 写失败整体回滚、记录停 WAIT 由任务重试;
     * {@code markEvidence} 按主键定点更新天然幂等, 重试安全</p>
     */
    @Override
    public void onSuccess(BlockEvidenceDTO record) {
        orderRepository.markEvidence(Long.valueOf(record.getBizNo()),
                record.getEvidenceState(),
                record.getEvidenceNo(),
                record.getChainTxHash());
    }
}
