package com.newzkl.platform.plugin.blockchain.domain.adapt.handler;

import cn.hutool.json.JSONObject;
import com.newzkl.platform.plugin.blockchain.model.dto.BlockEvidenceDTO;

import java.util.Optional;

/**
 * 上链业务节点扩展点 (策略接口)
 *
 * <p>每个业务节点一个实现类, 由 {@code EvidenceNodeDispatcher} 按事件键收集路由:
 * 发送侧经 {@code build} 个性化组装待上链记录, 任务侧上链成功后经 {@code onSuccess}
 * 做节点后置处理。新节点接入 = 在 {@code infrastructure/gateway/handler/} 平替一个实现类</p>
 *
 * @author noah
 */
public interface EvidenceNodeHandler {

    /**
     * 声明处理的来源事件
     *
     * <p>分发器路由依据, 多个实现声明同一事件将在启动时抛错;
     * 取值直接引用发送方共享常量 {@code MQ.Tag.*}, 与线上契约编译期对齐</p>
     *
     * @return 来源事件键 (如 MQ.Tag.GOODS_SPU_AUDIT_PASS)
     */
    String event();

    /**
     * 组装待上链记录 (模板方法)
     *
     * <p>常规节点继承 {@code AbstractEvidenceNodeHandler}, 只实现 {@code bizNoField()}
     * 与 {@code assemble()}: 基类提取业务编号并兜底回填 bizNo, 子类按业务编号
     * 查业务单据组装上链信息。直接实现本接口时自行回填 bizNo,
     * 身份过滤/缺业务编号等不命中场景返回 empty, 不产生脏记录</p>
     *
     * @param payload 消息负载解析后的 JSON (分发器统一解析, 解析失败不会进入本方法)
     * @return 待上链记录 (不命中返回 empty)
     */
    Optional<BlockEvidenceDTO> build(JSONObject payload);

    /**
     * 上链成功后置处理 (业务表冗余上链信息)
     *
     * <p>与存证记录置 SUCCESS 在同一事务内执行, 失败整体回滚由任务重试;
     * 重试会再次进入本方法, 实现必须幂等(at-least-once)</p>
     *
     * @param record 已上链记录 (含 evidenceNo/chainTxHash)
     */
    default void onSuccess(BlockEvidenceDTO record) {
    }
}
