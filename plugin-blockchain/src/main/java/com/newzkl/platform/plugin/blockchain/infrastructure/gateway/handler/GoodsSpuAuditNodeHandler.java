package com.newzkl.platform.plugin.blockchain.infrastructure.gateway.handler;

import cn.hutool.json.JSONObject;
import com.newzkl.platform.plugin.blockchain.model.dto.BlockEvidenceDTO;
import com.newzkl.platform.plugin.blockchain.model.enums.EvidenceBizType;
import org.springframework.stereotype.Component;

import java.util.Optional;

/**
 * 商品审核通过上链节点
 *
 * @author noah
 */
@Component
public class GoodsSpuAuditNodeHandler extends AbstractEvidenceNodeHandler {

    /**
     * 存证业务类型
     */
    private static final EvidenceBizType BIZ_TYPE = EvidenceBizType.GOODS_AUDIT;

    /**
     * 负载中业务编号字段名
     */
    private static final String BIZ_NO_FIELD = "spuId";

    @Override
    public String event() {
        return BIZ_TYPE.getEvent();
    }

    @Override
    public Optional<BlockEvidenceDTO> build(String message, JSONObject payload) {
        return baseRecord(message, payload, BIZ_TYPE, BIZ_NO_FIELD);
    }
}
