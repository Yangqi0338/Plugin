package com.newzkl.platform.plugin.blockchain.domain.adapt.handler;

import cn.hutool.json.JSONObject;
import com.newzkl.platform.plugin.blockchain.model.dto.BlockEvidenceDTO;

import java.util.List;

/**
 * 上链业务节点扩展点 (策略接口)
 *
 * @author noah
 */
public interface EvidenceNodeHandler {

    /**
     * 声明处理的来源事件
     */
    String event();

    /**
     * 组装待上链记录
     */
    List<BlockEvidenceDTO> build(JSONObject payload);

    /**
     * 上链成功后置处理
     */
    void onChainSuccess(BlockEvidenceDTO record);
}
