package com.newzkl.platform.plugin.blockchain.domain.adapt.handler;

import cn.hutool.json.JSONObject;
import com.newzkl.platform.base.common.ddd.model.enums.blockchain.BlockchainEnum.BizType;
import com.newzkl.platform.plugin.blockchain.model.dto.BlockEvidenceDTO;

import java.util.List;

/**
 * 上链业务节点扩展点 (策略接口)
 *
 * @author noah
 */
public interface EvidenceNodeHandler {

    /**
     * 声明处理的存证业务类型 (路由键取其事件键)
     */
    BizType bizType();

    /**
     * 组装待上链记录
     */
    List<BlockEvidenceDTO> build(JSONObject payload);
}
