package com.newzkl.platform.plugin.blockchain.domain;

import com.newzkl.platform.plugin.blockchain.model.dto.BlockEvidenceDTO;

import java.util.List;

/**
 * 知链存证领域端口
 *
 * <p>发送侧幂等落库 + 定时任务回填式存证的编排入口, 供 {@code BlockchainMQProducer} /
 * {@code BlockchainEvidenceJob} 调用</p>
 *
 * @author noah
 */
public interface EvidenceDomain {

    /**
     * 发送前幂等落一条待上链记录
     *
     * <p>按 (tag, bizNo) 判重: 已存在返回 false 且不重复插入(重发场景);
     * 记录插入失败抛异常, 由调用方决定是否阻断发送</p>
     *
     * @param record 待上链记录(含 tag/bizType/bizNo/content 快照)
     * @return 首次落库返回 true, 已存在返回 false
     */
    boolean preEvidence(BlockEvidenceDTO record);

    /**
     * 拉取待上链记录列表
     *
     * @param limit 限量
     * @return WAIT 状态记录列表
     */
    List<BlockEvidenceDTO> listWaiting(int limit);

    /**
     * 拉取已上链待后置记录列表
     *
     * @param limit 限量
     * @return SUCCESS 状态记录列表 (后置重试路径扫描用)
     */
    List<BlockEvidenceDTO> listPosted(int limit);

    /**
     * 回填式存证: 对记录快照算摘要并提交存证介质, 成功后原行回填 SUCCESS
     *
     * <p>区别于 {@code EvidenceFacade#evidence}(提交+新插一行), 本方法只更新既有记录,
     * 供定时任务对 WAIT 记录重试; retry_count 同时清零, 供后置处理重新计数</p>
     *
     * @param record 待上链记录
     */
    void submitEvidence(BlockEvidenceDTO record);

    /**
     * 节点后置处理: 按 tag 路由 handler 调 onSuccess, 完成后置 DONE
     *
     * <p>handler 抛异常原样上抛由调用方落 {@code markPostFail}; 已无 handler 的节点
     * (实现类下线) 告警并照常置 DONE, 防记录永久卡在 SUCCESS</p>
     *
     * @param record 已上链记录 (SUCCESS 状态)
     */
    void postProcess(BlockEvidenceDTO record);

    /**
     * 记录一次存证失败
     *
     * <p>重试次数 +1 并落失败原因; 达到重试上限置 FAIL 终态, 否则保持 WAIT 等待下轮</p>
     *
     * @param id       记录 id
     * @param reason   失败原因
     * @param maxRetry 重试上限
     */
    void markFail(Long id, String reason, int maxRetry);

    /**
     * 记录一次后置处理失败
     *
     * <p>重试次数 +1 并落失败原因; 达到重试上限置 POST_FAIL 终态, 否则保持 SUCCESS 等待下轮;
     * 链上存证不受影响, 仅后置未完成</p>
     *
     * @param id       记录 id
     * @param reason   失败原因
     * @param maxRetry 重试上限
     */
    void markPostFail(Long id, String reason, int maxRetry);
}
