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
     * 扣费段: 拉取待上链记录并推进到上链中
     *
     * <p>逐条 解析费用 → CAS(WAIT→CHAINING, 落 fee_cent) → 收费场景扣链账户费用;
     * CAS 先于扣费(决策: CAS 后扣费前崩溃 = 免费上链, 不双重扣费);
     * 余额不足置 FAIL 终态(钱未动不返还); 免费(record 无费用)直接推进零动账</p>
     *
     * @param limit 限量
     * @return 推进到上链中的条数
     */
    int chargeWaiting(int limit);

    /**
     * 拉取上链中记录列表
     *
     * @param limit 限量
     * @return CHAINING 状态记录列表
     */
    List<BlockEvidenceDTO> listChaining(int limit);

    /**
     * 处理一条上链中记录: 加分布式锁 → 链上预查 → 提交上链 → 事务提交
     *
     * <p>流程: 内部按 业务类型:业务编号 加 Redisson 分布式锁防多实例重复处理,
     * 抢锁失败(其它实例在处理)返回 false 跳过; 先按存证编号查链, 已存在(上次提交成功但
     * 本地未回填的中断窗口)直接取回交易 hash, 不重复上链; 不存在才提交
     * (费用已在扣费段扣过, 本段零动账)。
     * 成功后在同一事务内完成 回填 SUCCESS + 节点后置(业务表冗余)。
     * 失败处理内聚在本方法: 日志 + {@code markFail} 计数重试(未超限留 CHAINING,
     * 超限置 FAIL 终态退款)并返回 false, 不向调用方抛异常</p>
     *
     * @param record 上链中记录
     * @return true=本实例处理完成; false=抢锁失败被跳过
     */
    boolean process(BlockEvidenceDTO record);

    /**
     * 记录一次存证处理失败
     *
     * <p>重试次数 +1 并落失败原因, 状态留 CHAINING 等待下轮(重试零动账);
     * 达到重试上限置 FAIL 终态, 收费记录按 fee_cent 返还费用(仅真发生终态迁移时退一次)。
     * 链上可能已提交成功(事务失败场景), 重试经链上预查短路, 不会重复上链</p>
     *
     * @param id       记录 id
     * @param reason   失败原因
     */
    void markFail(Long id, String reason);

    /**
     * 手动重新上链 (上链失败 → 上链成功, 同步)
     *
     * <p>一次请求内完成 扣费(按 fee_cent, 单号加 -MR 后缀防财务域查重) → 上链 → 回填 SUCCESS
     * 与业务冗余; 数据库事务包住扣费与本地写(钱包扣费为本地 REQUIRED, 加入同一事务):
     * 余额不足抛业务异常(事务回滚, 钱未动, 留 FAIL); 上链提交失败同样整体回滚 ——
     * 扣款随事务冲销, 无需返还, 记录保持 FAIL 可再次手动重试, 抛带原因的业务异常</p>
     *
     * @param id 存证记录 id
     */
    void manualRetry(Long id);

    /**
     * 按筛选条件分页查存证记录
     *
     * @param query 筛选条件 (bizType/bizNo/evidenceNo/userId, 含分页参数)
     * @return 存证记录分页
     */
    IPage<BlockEvidenceDTO> pageByQuery(EvidenceQuery query);
}
