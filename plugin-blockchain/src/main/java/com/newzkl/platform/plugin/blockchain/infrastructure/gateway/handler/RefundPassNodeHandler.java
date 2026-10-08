package com.newzkl.platform.plugin.blockchain.infrastructure.gateway.handler;

import cn.hutool.core.util.StrUtil;
import com.newzkl.platform.base.biz.order.domain.adapt.repository.RefundRepository;
import com.newzkl.platform.base.biz.order.model.dto.RefundDTO;
import com.newzkl.platform.plugin.blockchain.model.dto.BlockEvidenceDTO;
import com.newzkl.platform.plugin.blockchain.model.enums.EvidenceBizType;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;

import java.util.Optional;

/**
 * 退货审核通过上链节点
 *
 * <p>按售后单 ID 查售后单据组装摘要 (读路径在订单域仓储端口 {@code RefundRepository})</p>
 *
 * @author noah
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class RefundPassNodeHandler extends AbstractEvidenceNodeHandler {

    /**
     * 存证业务类型
     */
    private static final EvidenceBizType BIZ_TYPE = EvidenceBizType.REFUND_PASS;

    /**
     * 售后单仓储端口
     */
    private final RefundRepository refundRepository;

    @Override
    public String event() {
        return BIZ_TYPE.getEvent();
    }

    @Override
    protected String bizNoField() {
        // RefundPassEvent 主键, 即售后单 ID
        return "id";
    }

    @Override
    protected Optional<BlockEvidenceDTO> assemble(String bizNo) {
        try {
            RefundDTO refund = refundRepository.refund(Long.parseLong(bizNo));
            if (refund == null) {
                log.warn("售后单据查询为空, 不产生存证记录, refundId : {}", bizNo);
                return Optional.empty();
            }
            BlockEvidenceDTO record = new BlockEvidenceDTO();
            record.setBizType(BIZ_TYPE);
            record.setSummary(StrUtil.format("售后单 {} 审核通过，关联交易单 {}，退款金额 {} 元",
                    refund.getCode(), refund.getOrderNo(), refund.getRefundAmount().getAmount().toPlainString()));
            return Optional.of(record);
        } catch (Exception e) {
            log.warn("售后单据查询失败, 跳过本次存证不阻断发送, refundId : {}", bizNo, e);
            return Optional.empty();
        }
    }
}
