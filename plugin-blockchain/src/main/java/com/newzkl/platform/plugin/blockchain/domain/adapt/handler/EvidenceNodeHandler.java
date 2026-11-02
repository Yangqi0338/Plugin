package com.newzkl.platform.plugin.blockchain.domain.adapt.handler;

import cn.hutool.json.JSONObject;
import com.newzkl.platform.plugin.blockchain.model.dto.BlockEvidenceDTO;

import java.util.List;

/**
 * 上链业务节点扩展点 (策略接口)
 *
 * <p>每个业务节点一个实现类, 由 {@code EvidenceNodeDispatcher} 按事件键收集路由:
 * 发送侧经 {@code build} 个性化组装待上链记录, 任务侧上链成功后经 {@code onChainSuccess}
 * 做节点后置处理。新节点接入 = 在 {@code infrastructure/gateway/handler/} 平替一个实现类</p>
 *
 * @author noah
 */
public interface EvidenceNodeHandler {

    /**
     * 声明处理的来源事件 (分发器路由依据, 重复事件键启动即抛错; 取值引用发送方常量 {@code MQ.Tag.*})
     */
    String event();

    /**
     * 组装待上链记录 (常规节点继承 {@code AbstractEvidenceNodeHandler};
     * 按 bizType 声明的上链归属角色可能多条, 不命中返回空列表不产生脏记录)
     */
    List<BlockEvidenceDTO> build(JSONObject payload);

    /**
     * 上链成功后置处理 (业务表冗余上链信息; 实现必须幂等, 重试安全)
     */
    void onChainSuccess(BlockEvidenceDTO record);
}
