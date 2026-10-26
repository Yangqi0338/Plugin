package com.newzkl.platform.plugin.blockchain.domain;

import com.baomidou.mybatisplus.core.metadata.IPage;
import com.newzkl.platform.plugin.blockchain.model.dto.BlockEvidenceDTO;
import com.newzkl.platform.plugin.blockchain.model.query.EvidenceQuery;

import java.util.List;

/**
 * 知链存证领域端口
 *
 * <p>发送侧幂等落库 + 定时任务"锁→预查→上链→事务提交"的编排入口, 供
 * {@code BlockchainMQProducer} / {@code BlockchainEvidenceJob} 调用。
 * 多实例并发由 {@code process} 内部以分布式锁(业务类型:业务编号)防护</p>
 *
 * @author noah
 */
public interface EvidenceDomain {

    /**
     * 发送前幂等落一条待上链记录
     *
     * <p>按 (bizType, bizNo) 判重: 已存在返回 false 且不重复插入(重发场景);
     * 记录插入失败抛异常, 由调用方决定是否阻断发送</p>
     *
     * @param record 待上链记录(含 bizType/bizNo/summary)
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
     * 处理一条待上链记录: 加分布式锁 → 链上预查 → 预扣费 → 提交上链 → 事务提交
     *
     * <p>流程: 内部按 业务类型:业务编号 加 Redisson 分布式锁防多实例重复处理,
     * 抢锁失败(其它实例在处理)返回 false 跳过; 先按存证编号查链, 已存在(上次提交成功但
     * 本地未回填的中断窗口)直接取回交易 hash, 不重复上链也不重复预扣; 不存在才提交。
     * 成功后在同一事务内完成 回填 SUCCESS + 节点后置(业务表冗余)。
     * 任一步失败原样上抛, 由调用方 {@code markFail} 计数重试</p>
     *
     * @param record 待上链记录
     * @return true=本实例处理完成; false=抢锁失败被跳过
     */
    boolean process(BlockEvidenceDTO record);

    /**
     * 记录一次存证处理失败
     *
     * <p>重试次数 +1 并落失败原因; 达到重试上限置 FAIL 终态, 否则回 WAIT 等待下轮。
     * 链上可能已提交成功(事务失败场景), 重试经链上预查短路, 不会重复上链</p>
     *
     * @param id       记录 id
     * @param reason   失败原因
     */
    void markFail(Long id, String reason);

    /**
     * 按筛选条件分页查存证记录
     *
     * @param query 筛选条件 (bizType/bizNo/evidenceNo/userId, 含分页参数)
     * @return 存证记录分页
     */
    IPage<BlockEvidenceDTO> pageByQuery(EvidenceQuery query);
}
