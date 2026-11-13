package com.newzkl.platform.plugin.blockchain.infrastructure.gateway.handler;

import cn.hutool.core.util.StrUtil;
import cn.hutool.json.JSONObject;
import com.newzkl.platform.plugin.blockchain.model.dto.BlockEvidenceDTO;
import com.newzkl.platform.base.common.ddd.model.enums.blockchain.BlockchainEnum.BizType;
import com.newzkl.platform.base.common.ddd.model.enums.finance.PurseEnum;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

/**
 * 结算打款完成上链节点
 *
 * @author noah
 */
@Slf4j
@Component
public class OrderSettleNodeHandler extends AbstractEvidenceNodeHandler {

    public OrderSettleNodeHandler() {
        super(BizType.ORDER_SETTLE, "settleRecordId");
    }

    @Override
    protected List<BlockEvidenceDTO> assemble(String bizNo, JSONObject payload) {
        Long supplierId = payload.getLong("supplierId");
        if (supplierId == null) {
            log.warn("负载缺供应商归属, 不产生存证记录, event : {}, settleRecordId : {}", event(), bizNo);
            return List.of();
        }
        // 事件金额为分, hutool 序列化输出元字符串; 缺金额取未知占位
        String settleAmount = StrUtil.blankToDefault(payload.getStr("settleAmount"), "未知");
        String summary = StrUtil.format("结算单 {} 打款完成, 结算金额 {} 元", bizNo, settleAmount);
        // 业务发生时间: 负载 occurredAt (结算打款完成时点)
        LocalDateTime bizTime = payload.getLocalDateTime("occurredAt", null);
        List<BlockEvidenceDTO> records = new ArrayList<>();
        for (PurseEnum.User role : bizType().getChainRoles()) {
            // 结算单据仅供应商归属, 其余角色 (枚举扩展新增时) 无归属跳过
            Long accountId = role == PurseEnum.User.SUPPLIER ? supplierId : null;
            if (accountId == null) {
                log.info("角色归属缺失, 跳过该角色存证, event : {}, role : {}, settleRecordId : {}", event(), role, bizNo);
                continue;
            }
            BlockEvidenceDTO record = newRecord(role, accountId, summary);
            record.setBizTime(bizTime);
            records.add(record);
        }
        return records;
    }
}
