package com.newzkl.platform.plugin.blockchain.infrastructure.gateway.handler;

import cn.hutool.core.util.StrUtil;
import cn.hutool.json.JSONObject;
import com.newzkl.platform.plugin.blockchain.domain.adapt.handler.EvidenceNodeHandler;
import com.newzkl.platform.plugin.blockchain.model.dto.BlockEvidenceDTO;
import com.newzkl.platform.plugin.blockchain.model.enums.EvidenceBizType;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;

import java.util.Optional;

/**
 * 渠道商分润结算上链节点
 *
 * <p>直接实现节点接口(不走查单据模板): {@code finance:channel:income} 由渠道商结算分润
 * 入账事务末尾投递, 负载自带结算单号与金额即结算事实本身, 无需反查业务单据;
 * 账号缺失返回 empty 不产生脏记录, 单号/金额缺失只降级摘要展示不阻断上链</p>
 *
 * @author noah
 */
@Slf4j
@Component
public class ChannelSettleNodeHandler implements EvidenceNodeHandler {

    /**
     * 存证业务类型
     */
    private static final EvidenceBizType BIZ_TYPE = EvidenceBizType.CHANNEL_SETTLE;

    @Override
    public String event() {
        return BIZ_TYPE.getEvent();
    }

    @Override
    public Optional<BlockEvidenceDTO> build(JSONObject payload) {
        String accountId = payload.getStr("accountId");
        if (StrUtil.isEmpty(accountId)) {
            log.warn("节点命中但负载缺业务编号字段, event : {}, bizNoField : accountId", event());
            return Optional.empty();
        }
        BlockEvidenceDTO record = new BlockEvidenceDTO();
        record.setBizType(BIZ_TYPE);
        record.setBizNo(accountId);
        record.setSummary(StrUtil.format("渠道商分润结算入账，结算单 {}，结算金额 {} 元",
                payload.getStr("settleOrderNo"), payload.getStr("amount")));
        return Optional.of(record);
    }
}
