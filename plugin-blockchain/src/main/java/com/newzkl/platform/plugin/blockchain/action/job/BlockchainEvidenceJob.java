package com.newzkl.platform.plugin.blockchain.action.job;

import com.newzkl.platform.plugin.blockchain.domain.EvidenceDomain;
import com.newzkl.platform.plugin.blockchain.infrastructure.config.BlockchainEvidenceProperties;
import com.newzkl.platform.plugin.blockchain.model.dto.BlockEvidenceDTO;
import com.xxl.job.core.handler.annotation.XxlJob;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.redisson.api.RLock;
import org.redisson.api.RedissonClient;
import org.springframework.stereotype.Component;

import java.util.List;
import java.util.concurrent.TimeUnit;

/**
 * 上链存证定时任务
 *
 * <p>单任务闭环: 扫 WAIT → 逐条按 业务类型:业务编号 加分布式锁 → 预查上链 → 事务提交。
 * 多实例并发由 Redisson 分布式锁防重复处理(抢锁失败本轮跳过);
 * 单条失败不中断本轮, markFail 计数重试, 超限置 FAIL 人工介入</p>
 *
 * @author noah
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class BlockchainEvidenceJob {

    /**
     * 存证处理分布式锁键前缀 (后拼 业务类型:业务编号)
     */
    private static final String LOCK_KEY_PREFIX = "blockchain:evidence:";

    /**
     * 锁租约时长(秒): 须覆盖单条 预查+链提交+事务 的最长耗时
     */
    private static final int LOCK_LEASE_SECONDS = 60;

    private final EvidenceDomain evidenceDomain;

    private final RedissonClient redissonClient;

    /**
     * 上链存证任务
     */
    @XxlJob("blockchainEvidence")
    public void blockchainEvidence() {
        List<BlockEvidenceDTO> waiting = evidenceDomain.listWaiting(BlockchainEvidenceProperties.batchSize);
        int success = 0;
        for (BlockEvidenceDTO record : waiting) {
            if (processWithLock(record)) {
                success++;
            }
        }
        log.info("blockchainEvidence 完成 上链 {}/{}", success, waiting.size());
    }

    /**
     * 按业务类型:业务编号 加分布式锁后处理单条记录
     *
     * @param record 待上链记录
     * @return 处理成功返回 true; 抢锁失败/处理失败返回 false
     */
    private boolean processWithLock(BlockEvidenceDTO record) {
        RLock lock = redissonClient.getLock(LOCK_KEY_PREFIX
                + record.getBizType() + ":" + record.getBizNo());
        boolean locked = false;
        try {
            // 等待 0 秒: 多实例争锁时立即放弃, 该记录由抢到锁的实例处理
            locked = lock.tryLock(0, LOCK_LEASE_SECONDS, TimeUnit.SECONDS);
            if (!locked) {
                log.info("存证记录已被其它实例加锁, 本轮跳过, bizType : {}, bizNo : {}",
                        record.getBizType(), record.getBizNo());
                return false;
            }
            evidenceDomain.process(record);
            return true;
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            log.warn("存证分布式锁等待被中断, bizType : {}, bizNo : {}",
                    record.getBizType(), record.getBizNo(), e);
            return false;
        } catch (Exception e) {
            log.error("上链存证失败, id : {}, bizType : {}, bizNo : {}",
                    record.getId(), record.getBizType(), record.getBizNo(), e);
            evidenceDomain.markFail(record.getId(), e.getMessage());
            return false;
        } finally {
            if (locked && lock.isLocked() && lock.isHeldByCurrentThread()) {
                lock.unlock();
            }
        }
    }
}
