package com.newzkl.platform.plugin.blockchain.domain.impl;

import cn.hutool.core.util.StrUtil;
import cn.hutool.json.JSONObject;
import com.baomidou.mybatisplus.core.metadata.IPage;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.newzkl.platform.base.common.core.mq.infrastructure.utils.MQUtil;
import com.newzkl.platform.base.common.core.mq.model.constant.MQ;
import com.newzkl.platform.plugin.blockchain.domain.EvidenceDomain;
import com.newzkl.platform.plugin.blockchain.domain.EvidenceNoGenerator;
import com.newzkl.platform.plugin.blockchain.domain.adapt.repository.EvidenceRepository;
import com.newzkl.platform.plugin.blockchain.domain.adapt.api.ChainAccountApi;
import com.newzkl.platform.plugin.blockchain.domain.adapt.api.EvidenceSubmitApi;
import com.newzkl.platform.plugin.blockchain.domain.adapt.api.BlockchainConfigApi;
import com.newzkl.platform.plugin.blockchain.config.BlockchainEvidenceProperties;
import com.newzkl.platform.plugin.blockchain.facade.model.BlockchainConfigVO;
import com.newzkl.platform.plugin.blockchain.model.dto.BlockEvidenceDTO;
import com.newzkl.platform.plugin.blockchain.model.dto.EvidenceVerifyDTO;
import com.newzkl.platform.plugin.blockchain.model.dto.EvidenceVerifyLogDTO;
import com.newzkl.platform.base.common.ddd.model.enums.blockchain.BlockchainEnum.BizType;
import com.newzkl.platform.plugin.blockchain.model.event.BlockchainOnChainEvent;
import com.newzkl.platform.plugin.blockchain.model.event.BlockchainVerifyEvent;
import com.newzkl.platform.plugin.blockchain.model.query.EvidenceQuery;
import com.newzkl.platform.plugin.blockchain.model.update.EvidenceUpdate;
import com.newzkl.platform.base.common.ddd.model.enums.blockchain.BlockchainEnum.State;
import com.newzkl.platform.base.common.ddd.model.enums.blockchain.BlockchainEnum.VerifyChannel;
import com.newzkl.platform.base.common.ddd.model.enums.blockchain.BlockchainEnum.VerifyResult;
import com.newzkl.platform.base.common.core.model.exception.BaseErrorCode;
import com.newzkl.platform.base.common.core.model.exception.BusinessException;
import com.newzkl.platform.base.common.ddd.model.auth.SecurityUtils;
import com.newzkl.platform.base.common.ddd.model.enums.account.AccountEnum;
import com.newzkl.platform.base.common.ddd.model.enums.finance.PurseEnum;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.redisson.api.RLock;
import org.redisson.api.RedissonClient;
import org.springframework.dao.DuplicateKeyException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.transaction.support.TransactionTemplate;

import java.time.LocalDateTime;
import java.util.List;
import java.util.concurrent.TimeUnit;

/**
 * 知链存证领域实现
 *
 * @author noah
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class EvidenceDomainImpl implements EvidenceDomain {
    /**
     * 存证处理分布式锁键前缀
     */
    private static final String LOCK_KEY_PREFIX = "blockchain:evidence:";

    private final EvidenceRepository evidenceRepository;

    private final EvidenceSubmitApi evidenceSubmitApi;

    private final EvidenceNodeDispatcher evidenceNodeDispatcher;

    private final BlockchainConfigApi blockchainConfigApi;

    private final ChainAccountApi chainAccountApi;

    private final RedissonClient redissonClient;

    private final PlatformTransactionManager transactionManager;


    @Override
    public IPage<BlockEvidenceDTO> pageByQuery(EvidenceQuery query) {
        EvidenceQuery fixed = new EvidenceQuery();
        fixed.reset(query);
        AccountScope scope = loginScope();
        if (scope == null) {
            return new Page<>(query.getPageNo(), query.getPageSize(), 0);
        }
        if (scope.accountId() != null) {
            fixed.setAccountIdList(List.of(scope.accountId()));
            fixed.setAccountType(scope.accountType());
        }
        fixed.setExcludeState(State.WAIT);
        return evidenceRepository.pageByQuery(fixed);
    }

    /**
     * 发送前幂等落一条待上链记录 (按 bizType+bizNo+accountType 判重, 并发撞唯一索引视为已存在, 不阻断发送)
     */
    @Override
    public boolean preEvidence(BlockEvidenceDTO record) {
        if (record.getEvidenceState() == null) {
            record.setEvidenceState(State.WAIT);
        }
        record.setEvidenceNo(EvidenceNoGenerator.generate(evidenceSubmitApi.clientId()));
        if (evidenceRepository.find(null, record.getBizType(), record.getBizNo(), record.getAccountType()) != null) {
            return false;
        }
        try {
            evidenceRepository.create(record);
            return true;
        } catch (DuplicateKeyException e) {
            // 并发窗口撞唯一索引, 视为已存在, 不阻断发送
            log.info("存证记录并发重复, bizType : {}, bizNo : {}", record.getBizType(), record.getBizNo());
            return false;
        }
    }

    /**
     * 扣费段: 扫描待上链记录逐条加锁推进
     *
     * <p>单条失败不中断本轮; 分布式锁等待 0 秒, 多实例争锁时该记录由抢到锁的实例处理</p>
     */
    @Override
    public void processCharge() {
        EvidenceQuery query = new EvidenceQuery();
        query.setEvidenceState(State.WAIT);
        query.resetQueryList(BlockchainEvidenceProperties.batchSize);
        List<BlockEvidenceDTO> records = evidenceRepository.pageByQuery(query).getRecords();
        for (BlockEvidenceDTO record : records) {
            RLock lock = redissonClient.getLock(LOCK_KEY_PREFIX + record.getBizType() + ":" + record.getBizNo());
            boolean locked = false;
            try {
                locked = lock.tryLock(0, 60, TimeUnit.SECONDS);
                if (!locked) {
                    log.info("存证记录已被其它实例加锁, 本轮跳过扣费, bizType : {}, bizNo : {}", record.getBizType(), record.getBizNo());
                    continue;
                }
                charge(record);
            } catch (InterruptedException e) {
                Thread.currentThread().interrupt();
                log.warn("扣费段分布式锁等待被中断, bizType : {}, bizNo : {}", record.getBizType(), record.getBizNo(), e);
            } finally {
                if (locked && lock.isLocked() && lock.isHeldByCurrentThread()) {
                    lock.unlock();
                }
            }
        }
    }

    /**
     * 单条扣费
     */
    private void charge(BlockEvidenceDTO record) {
        // 解析本条记录的上链费用 (金额落 fee_cent 供终态退款), 免费上链为 null
        Long feeCent = null;
        BlockchainConfigVO platformConfig = blockchainConfigApi.queryConfig();
        if (platformConfig.controlled(record.getBizType())) {
            Long chainPrice = platformConfig.getChainPrice();
            if (chainPrice != null && chainPrice > 0) {
                if (record.getAccountId() == null) {
                    log.warn("记录缺扣费账户, 按免费上链放行, id : {}, bizType : {}, bizNo : {}",
                            record.getId(), record.getBizType(), record.getBizNo());
                } else {
                    feeCent = chainPrice;
                }
            }
        }
        if (!evidenceRepository.update(new EvidenceUpdate().setId(record.getId())
                .setExpect(State.WAIT).setTarget(State.CHAINING).setFeeCent(feeCent))) {
            return;
        }
        if (feeCent == null) {
            return;
        }
        boolean deducted = chainAccountApi.deductFee(record.getAccountId(), record.getAccountType(),
                feeCent, record.getEvidenceNo(), record.getBizType().getDesc());
        if (!deducted) {
            evidenceRepository.update(new EvidenceUpdate().setId(record.getId())
                    .setTarget(State.FAIL)
                    .setFailReason("上链失败: 费用不足, 请充值后重试")
                    .setCountRetry(true));
            log.info("扣链账户费用失败, 记录置上链失败, id : {}, evidenceNo : {}, accountId : {}",
                    record.getId(), record.getEvidenceNo(), record.getAccountId());
        }
    }


    /**
     * 上链段: 扫描上链中记录逐条加锁提交上链
     */
    @Override
    public void processOnChain() {
        EvidenceQuery query = new EvidenceQuery();
        query.setEvidenceState(State.CHAINING);
        query.resetQueryList(BlockchainEvidenceProperties.batchSize);
        List<BlockEvidenceDTO> records = evidenceRepository.pageByQuery(query).getRecords();
        for (BlockEvidenceDTO record : records) {
            RLock lock = redissonClient.getLock(LOCK_KEY_PREFIX + record.getBizType() + ":" + record.getBizNo());
            boolean locked = false;
            try {
                // 等待 0 秒: 多实例争锁时立即放弃, 该记录由抢到锁的实例处理
                locked = lock.tryLock(0, 60, TimeUnit.SECONDS);
                if (!locked) {
                    log.info("存证记录已被其它实例加锁, 本轮跳过, bizType : {}, bizNo : {}", record.getBizType(), record.getBizNo());
                    continue;
                }
                doProcess(record);
            } catch (InterruptedException e) {
                Thread.currentThread().interrupt();
                log.warn("存证分布式锁等待被中断, bizType : {}, bizNo : {}", record.getBizType(), record.getBizNo(), e);
            } catch (Exception e) {
                log.error("上链存证失败, id : {}, bizType : {}, bizNo : {}",
                        record.getId(), record.getBizType(), record.getBizNo(), e);
                markFail(record.getId(), e.getMessage());
            } finally {
                if (locked && lock.isLocked() && lock.isHeldByCurrentThread()) {
                    lock.unlock();
                }
            }
        }
    }


    /**
     * 单条上链编排 (调用方已持分布式锁): 链上预查 → 提交上链 → 事务提交; 费用已在扣费段扣过, 本编排零动账
     */
    private void doProcess(BlockEvidenceDTO record) {
        // TODO 哈希源待定: 原 content 字段已删, contentHash 暂为空值透传, 定稿后在此补计算
        String contentHash = record.getContentHash();
        // 链上预查: 上次提交成功但本地未回填的中断窗口, 直接取回交易 hash 不重复上链
        String chainTxHash = evidenceSubmitApi.queryChainTxHash(record.getBizType(), record.getEvidenceNo()).orElse(null);
        if (chainTxHash == null) {
            chainTxHash = evidenceSubmitApi.submit(record.getBizType(), record.getEvidenceNo(), contentHash, buildMeta(record));
        }

        commitSuccess(record, contentHash, chainTxHash);
    }

    /**
     * 事务提交上链结果: 回填 SUCCESS 与节点后置(业务表冗余)原子生效
     */
    private void commitSuccess(BlockEvidenceDTO record, String contentHash, String chainTxHash) {
        TransactionTemplate transactionTemplate = new TransactionTemplate(transactionManager);
        transactionTemplate.execute(status -> {
            evidenceRepository.update(EvidenceUpdate.success(record.getId(), contentHash, chainTxHash));
            // 回填内存对象使 record 与库内行一致, 节点 onChainSuccess 可读取链上结果
            record.setContentHash(contentHash);
            record.setChainTxHash(chainTxHash);
            record.setEvidenceState(State.SUCCESS);
            // 节点后置处理 (业务表冗余上链信息)
            BizType bizType = record.getBizType();
            evidenceNodeDispatcher.route(bizType.getEvent()).ifPresentOrElse(
                    handler -> handler.onChainSuccess(record),
                    () -> log.warn("节点后置处理无对应 handler(实现类已下线?), event : {}, id : {}", bizType.getEvent(), record.getId()));
            return true;
        });
        // ---- 事务已提交, 以下为事务外动作 ----
        // 投递上链成功事件 (BI 统计口径; 事务外投递防消费早读, 发送失败不阻断), 勿移入上方事务 lambda
        MQUtil.send(MQ.Tag.BLOCKCHAIN_ON, new BlockchainOnChainEvent(
                record.getAccountId(), record.getAccountType(), record.getId(), record.getBizType(), LocalDateTime.now()));
        log.info("上链成功事件已投递, tag : {}, id : {}, accountType : {}, accountId : {}, bizType : {}",
                MQ.Tag.BLOCKCHAIN_ON, record.getId(), record.getAccountType(), record.getAccountId(), record.getBizType());
        log.info("上链存证完成, id : {}, bizType : {}, bizNo : {}, evidenceNo : {}", record.getId(),
                record.getBizType(), record.getBizNo(), record.getEvidenceNo());
    }


    /**
     * 构建上链 meta (数值码 + 枚举名 + 事件键自包含, 脱离代码字典亦可读; 未知码只落数值不阻断)
     */
    private String buildMeta(BlockEvidenceDTO record) {
        BizType bizType = record.getBizType();
        JSONObject meta = new JSONObject().set("bizType", bizType == null ? null : bizType.getCode());
        if (bizType != null) {
            meta.set("bizNode", bizType.name()).set("event", bizType.getEvent());
        }
        return meta.toString();
    }


    /**
     * 记录一次存证处理失败 (计数 +1, 超限置 FAIL 终态; 重试经链上预查短路不会重复上链)
     */
    private void markFail(Long id, String reason) {
        BlockEvidenceDTO record = evidenceRepository.find(id, null, null, null);
        boolean reachLimit = record != null && record.getRetryCount() != null
                && record.getRetryCount() + 1 >= BlockchainEvidenceProperties.maxRetry;
        State nextState = reachLimit ? State.FAIL : State.CHAINING;
        boolean updated = evidenceRepository.update(new EvidenceUpdate().setId(id)
                .setTarget(nextState).setFailReason(reason).setCountRetry(true));
        // 终态迁移成功才退款: 守卫重复退款(并发/重入下 update 条件更新只有一方命中)
        if (reachLimit && updated && record.getFeeCent() != null) {
            chainAccountApi.refundFee(record.getAccountId(),
                    record.getAccountType(),
                    record.getFeeCent(),
                    record.getEvidenceNo(),
                    record.getBizType().getDesc());
        }
    }

    @Transactional(rollbackFor = Exception.class)
    @Override
    public void manualRetry(Long id) {
        BlockEvidenceDTO record = evidenceRepository.find(id, null, null, null);
        if (record == null) {
            throw new BusinessException(BaseErrorCode.PARAM, "存证记录不存在");
        }
        // 非平台仅可重试自己链账户的记录 (越权与不存在同文案防探测); 先于 tryLock, 越权请求不消耗分布式锁
        checkOwn(record);
        RLock lock = redissonClient.getLock(LOCK_KEY_PREFIX + record.getBizType() + ":" + record.getBizNo());
        boolean locked = false;
        try {
            locked = lock.tryLock(0, 60, TimeUnit.SECONDS);
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
        }
        if (!locked) {
            // 双击/与任务侧并发: 立即拒绝, 由前端提示
            throw new BusinessException(BaseErrorCode.EXECUTE, "重新上链处理中, 请勿重复提交");
        }
        try {
            doManualRetry(record);
        } finally {
            if (lock.isLocked() && lock.isHeldByCurrentThread()) {
                lock.unlock();
            }
        }
    }

    /**
     * 手动重新上链单条编排 (调用方已持分布式锁): 锁内复核 → 扣费 → 上链 → 回填
     *
     * <p>不走 CHAINING 间态, FAIL 直落 SUCCESS; 扣费与回填同处外层数据库事务,
     * 上链失败抛业务异常统一回滚冲销扣款, 记录保持 FAIL 原因仅回传前端不落库;
     * 扣费单号加 -MR 后缀避财务域同号查重</p>
     */
    private void doManualRetry(BlockEvidenceDTO record) {
        BlockEvidenceDTO current = evidenceRepository.find(record.getId(), null, null, null);
        if (current == null || current.getEvidenceState() != State.FAIL) {
            throw new BusinessException(BaseErrorCode.PARAM, "仅上链失败记录可重新上链");
        }
        Long feeCent = current.getFeeCent();
        if (feeCent != null && !chainAccountApi.deductFee(current.getAccountId(), current.getAccountType(),
                feeCent, retryBizNo(current.getEvidenceNo()), current.getBizType().getDesc())) {
            throw new BusinessException(BaseErrorCode.EXECUTE, "上链失败: 费用不足, 请充值后重试");
        }
        try {
            doProcess(current);
        } catch (Exception e) {
            // 扣款随外层事务回滚冲销, 不返还; 记录保持 FAIL, 原因仅回传前端不落库
            log.error("手动重新上链失败, 事务回滚, id : {}, evidenceNo : {}", current.getId(), current.getEvidenceNo(), e);
            throw new BusinessException(BaseErrorCode.EXECUTE, "重新上链失败: " + e.getMessage());
        }
    }

    /**
     * 手动重试扣费业务单号: 存证编号加 -MR 后缀 (原编号已被自动扣费段占用, 同号再扣被财务域查重拦截)
     */
    private String retryBizNo(String evidenceNo) {
        return evidenceNo + "-MR";
    }

    @Override
    public EvidenceVerifyDTO verify(Long id) {
        BlockEvidenceDTO record = evidenceRepository.find(id, null, null, null);
        if (record == null) {
            throw new BusinessException(BaseErrorCode.PARAM, "存证记录不存在");
        }
        // 非平台仅可核验自己链账户的记录 (越权与不存在同文案防探测); 先于核验历史/链回查副作用
        checkOwn(record);
        // 已核验记录核验 = 查询语义: 直接回显卡片字段, 不回查链不改状态
        if (record.getEvidenceState() == State.VERIFIED) {
            evidenceRepository.saveVerifyLog(record);
            publishVerifyEvent(record, VerifyResult.PASS);
            return assembleVerifyResult(record);
        }
        if (record.getEvidenceState() != State.SUCCESS) {
            throw new BusinessException(BaseErrorCode.PARAM, "仅已上链记录可核验");
        }
        if (StrUtil.isBlank(record.getChainTxHash())) {
            throw new BusinessException(BaseErrorCode.PARAM, "记录缺少链上交易 hash, 无法核验");
        }
        // 链上回查: 未查到或与本地回执不一致都视为核验不通过, 记录保持已上链
        String chainTxHash = evidenceSubmitApi.queryChainTxHash(record.getBizType(), record.getEvidenceNo()).orElse(null);
        if (chainTxHash == null) {
            publishVerifyEvent(record, VerifyResult.FAIL);
            throw new BusinessException(BaseErrorCode.CUSTOM, "核验失败: 链上未查到该存证");
        }
        if (!record.getChainTxHash().equals(chainTxHash)) {
            log.error("链上核验 hash 不一致, id : {}, evidenceNo : {}, 本地 : {}, 链上 : {}",
                    record.getId(), record.getEvidenceNo(), record.getChainTxHash(), chainTxHash);
            publishVerifyEvent(record, VerifyResult.FAIL);
            throw new BusinessException(BaseErrorCode.CUSTOM, "核验失败: 链上交易与本地回执不一致");
        }

        TransactionTemplate transactionTemplate = new TransactionTemplate(transactionManager);
        transactionTemplate.execute(status -> {
            evidenceRepository.update(new EvidenceUpdate().setId(record.getId())
                    .setExpect(State.SUCCESS).setTarget(State.VERIFIED));
            evidenceRepository.saveVerifyLog(record);
            return true;
        });

        publishVerifyEvent(record, VerifyResult.PASS);

        return assembleVerifyResult(record);
    }


    /**
     * 投递存证核验事件 (BI 统计口径, 通过/拦截共用; 渠道按登录身份: 平台走监管审计, 其余按供应商核验)
     */
    private void publishVerifyEvent(BlockEvidenceDTO record, VerifyResult result) {
        VerifyChannel channel = isPlatform() ? VerifyChannel.PLATFORM : VerifyChannel.SUPPLIER;
        MQUtil.send(MQ.Tag.BLOCKCHAIN_VERIFY, new BlockchainVerifyEvent(
                record.getAccountId(), record.getId(), channel, result, LocalDateTime.now()));
        log.info("存证核验事件已投递, tag : {}, id : {}, accountId : {}, channel : {}, result : {}",
                MQ.Tag.BLOCKCHAIN_VERIFY, record.getId(), record.getAccountId(), channel, result);
    }


    @Override
    public List<BlockEvidenceDTO> listRecentChained() {
        AccountScope scope = loginScope();
        if (scope == null) {
            return List.of();
        }
        return evidenceRepository.listRecentChained(10, scope.accountId(), scope.accountType());
    }


    @Override
    public List<EvidenceVerifyLogDTO> listRecentVerifyLogs() {
        AccountScope scope = loginScope();
        if (scope == null) {
            return List.of();
        }
        return evidenceRepository.listRecentVerifyLogs(10, scope.accountId(), scope.accountType());
    }

    /**
     * 解析当前登录人的链账户圈定 (平台侧 UNSCOPED 不圈定; 非平台无登录态返回 null, 调用方按空结果处理)
     */
    private AccountScope loginScope() {
        if (isPlatform()) {
            return AccountScope.UNSCOPED;
        }
        Long accountId = SecurityUtils.getAccountId();
        PurseEnum.User user = PurseEnum.User.getByRole(SecurityUtils.getIdentity());
        Integer loginAccountType = user == null ? null : user.getCode();
        return accountId == null ? null : new AccountScope(accountId, loginAccountType);
    }

    /**
     * 登录人链账户圈定参数 (accountId null = 平台侧不圈定; accountType 身份未映射为 null)
     */
    private record AccountScope(Long accountId, Integer accountType) {

        /**
         * 平台侧不圈定 (查全量)
         */
        static final AccountScope UNSCOPED = new AccountScope(null, null);
    }

    /**
     * 当前登录人是否平台侧 (identity 为 null 按非平台处理, 涉扣费宁可拒不可放)
     */
    private boolean isPlatform() {
        AccountEnum.Identity identity = SecurityUtils.getIdentity();
        return identity == AccountEnum.Identity.PLATFORM || identity == AccountEnum.Identity.EMP;
    }

    /**
     * 归属校验: 非平台仅可操作自己链账户的记录 (越权与不存在同文案防 id 探测, record 为 null 一并覆盖)
     */
    private void checkOwn(BlockEvidenceDTO record) {
        if (isPlatform()) {
            return;
        }
        Long accountId = SecurityUtils.getAccountId();
        if (accountId == null || record == null || !accountId.equals(record.getAccountId())) {
            throw new BusinessException(BaseErrorCode.PARAM, "存证记录不存在");
        }
    }

    /**
     * 组装核验结果 (本地记录直出; 区块高度/存证主体名称数据源未接本期留空, 链名称取自介质客户端)
     */
    private EvidenceVerifyDTO assembleVerifyResult(BlockEvidenceDTO record) {
        EvidenceVerifyDTO result = new EvidenceVerifyDTO();
        result.setEvidenceNo(record.getEvidenceNo());
        result.setBizTypeDesc(record.getBizType() == null ? null : record.getBizType().getDesc());
        result.setContentHash(record.getContentHash());
        result.setChainTxHash(record.getChainTxHash());
        result.setEvidenceTime(record.getEvidenceTime());
        result.setChainName(evidenceSubmitApi.chainName(record.getClientId()));
        return result;
    }
}
