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
     * 个性化组装待上链记录
     *
     * <p>默认摘要对象为 message 原文(保证已存记录 hash 可 verify), 需差异化摘要内容时
     * 覆写 content 即可; 身份过滤/缺业务编号等不命中场景返回 empty, 不产生脏记录</p>
     *
     * @param message 消息负载原文
     * @param payload 消息负载解析后的 JSON (分发器统一解析, 解析失败不会进入本方法)
     * @return 待上链记录 (不命中返回 empty)
     */
    Optional<BlockEvidenceDTO> build(String message, JSONObject payload);

    /**
     * 上链成功后置处理
     *
     * <p>由定时任务在链上存证回填成功后调用; 失败会按重试上限反复重入,
     * 实现必须幂等(at-least-once); 抛异常只推进自身重试状态, 不影响已完成的链上存证</p>
     *
     * @param record 已上链记录 (含 evidenceNo/chainTxHash)
     */
    default void onSuccess(BlockEvidenceDTO record) {
    }
}
