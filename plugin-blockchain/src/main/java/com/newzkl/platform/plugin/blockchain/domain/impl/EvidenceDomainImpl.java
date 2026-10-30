package com.newzkl.platform.plugin.blockchain.domain.impl;

import cn.hutool.core.date.DateUtil;
import cn.hutool.core.util.StrUtil;
import cn.hutool.json.JSONObject;
import com.baomidou.mybatisplus.core.metadata.IPage;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.newzkl.platform.base.common.core.mq.infrastructure.utils.MQUtil;
import com.newzkl.platform.base.common.core.mq.model.constant.MQ;
import com.newzkl.platform.base.common.core.utils.generator.SnowflakeGenerator;
import com.newzkl.platform.plugin.blockchain.domain.EvidenceDomain;
import com.newzkl.platform.plugin.blockchain.domain.adapt.repository.EvidenceRepository;
import com.newzkl.platform.plugin.blockchain.domain.adapt.api.ChainAccountApi;
import com.newzkl.platform.plugin.blockchain.domain.adapt.api.EvidenceSubmitApi;
import com.newzkl.platform.plugin.blockchain.domain.adapt.api.BlockchainConfigApi;
import com.newzkl.platform.plugin.blockchain.config.BlockchainEvidenceProperties;
import com.newzkl.platform.plugin.blockchain.facade.model.BlockchainConfigVO;
import com.newzkl.platform.plugin.blockchain.model.dto.BlockEvidenceDTO;
import com.newzkl.platform.plugin.blockchain.model.dto.EvidenceVerifyDTO;
import com.newzkl.platform.plugin.blockchain.model.dto.EvidenceVerifyLogDTO;
import com.newzkl.platform.base.common.core.model.enums.EvidenceBizType;
import com.newzkl.platform.plugin.blockchain.model.event.BlockchainOnChainEvent;
import com.newzkl.platform.plugin.blockchain.model.event.BlockchainVerifyEvent;
import com.newzkl.platform.plugin.blockchain.model.query.EvidenceQuery;
import com.newzkl.platform.base.common.core.model.enums.EvidenceStateEnum;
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
import java.util.Map;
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
     * 存证编号前缀
     */
    private static final String EVIDENCE_NO_PREFIX = "CKC";

    /**
     * 余额不足失败原因 (页面上链失败展示文案)
     */
    private static final String FAIL_REASON_INSUFFICIENT = "上链失败: 费用不足, 请充值后重试";

    /**
     * 存证处理分布式锁键前缀
     */
    private static final String LOCK_KEY_PREFIX = "blockchain:evidence:";

    /**
     * 核验结果码: 通过
     */
    private static final int VERIFY_RESULT_PASS = 1;

    /**
     * 核验结果码: 异常拦截 (链上未查到 / hash 不一致)
     */
    private static final int VERIFY_RESULT_BLOCKED = 2;

    /**
     * 核验渠道码: 供应商核验 (登录主体核验自己链账户记录)
     */
    private static final int VERIFY_CHANNEL_SUPPLIER = 2;

    /**
     * 核验渠道码: 监管/审计通道 (平台侧核验任意记录)
     */
    private static final int VERIFY_CHANNEL_PLATFORM = 4;

    /**
     * 锁租约时长(秒): 须覆盖单条 预查+链提交+事务 的最长耗时
     */
    private static final int LOCK_LEASE_SECONDS = 60;

    /**
     * 链名称静态映射 (存证介质标识 → 展示名, 未收录介质返回 null)
     */
    private static final Map<String, String> CHAIN_NAMES = Map.of("ckc", "中国知链 CKC 主网");

    /**
     * 快捷试例/历史记录取数限量
     */
    private static final int RECENT_LIMIT = 10;

    private final EvidenceRepository evidenceRepository;

    private final EvidenceSubmitApi evidenceSubmitApi;

    private final EvidenceNodeDispatcher evidenceNodeDispatcher;

    private final BlockchainConfigApi blockchainConfigApi;

    private final ChainAccountApi chainAccountApi;

    private final RedissonClient redissonClient;

    private final PlatformTransactionManager transactionManager;

    /**
     * 发送前幂等落一条待上链记录
     *
     * <p>查重与插入两步, 事务保证一致性; 并发下唯一索引兜底;
     * 存证编号落库时即生成(雪花算法), 与上链成败解耦</p>
     */
    @Transactional
    @Override
    public boolean preEvidence(BlockEvidenceDTO record) {
        if (record.getEvidenceState() == null) {
            record.setEvidenceState(EvidenceStateEnum.WAIT);
        }
        record.setEvidenceNo(generateEvidenceNo());
        if (evidenceRepository.findByBizTypeAndBizNo(record.getBizType(), record.getBizNo()) != null) {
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

    @Override
    public int chargeWaiting(int limit) {
        List<BlockEvidenceDTO> waiting = evidenceRepository.listByState(EvidenceStateEnum.WAIT, limit);
        int charged = 0;
        for (BlockEvidenceDTO record : waiting) {
            if (charge(record)) {
                charged++;
            }
        }
        return charged;
    }

    /**
     * 单条扣费段推进: CAS(WAIT→CHAINING, 落 fee_cent) 先行, 收费场景再扣链账户费用
     *
     * <p>CAS 守卫 WAIT: 已推进的记录条件更新 0 行, 重入不重复扣费;
     * CAS 后扣费前崩溃 = 上链中未扣费, 下轮上链段按免费上链放行(平台损一单费, 不双重扣费);
     * 扣费失败(余额不足/科目缺失/结果未知)置 FAIL 终态, 钱未动不返还</p>
     *
     * @param record 待上链记录
     * @return true=推进到上链中; false=CAS 未命中或已置失败
     */
    private boolean charge(BlockEvidenceDTO record) {
        Long feeCent = resolveFee(record);
        if (!evidenceRepository.markChaining(record.getId(), feeCent)) {
            return false;
        }
        if (feeCent == null) {
            return true;
        }
        boolean deducted = chainAccountApi.deductFee(record.getAccountId(), record.getAccountType(),
                feeCent, record.getEvidenceNo(), record.getBizType().getDesc());
        if (!deducted) {
            evidenceRepository.updateRetry(record.getId(), FAIL_REASON_INSUFFICIENT, EvidenceStateEnum.FAIL);
            log.info("扣链账户费用失败, 记录置上链失败, id : {}, evidenceNo : {}, accountId : {}",
                    record.getId(), record.getEvidenceNo(), record.getAccountId());
            return false;
        }
        return true;
    }

    @Override
    public List<BlockEvidenceDTO> listChaining(int limit) {
        return evidenceRepository.listByState(EvidenceStateEnum.CHAINING, limit);
    }

    @Override
    public boolean process(BlockEvidenceDTO record) {
        RLock lock = redissonClient.getLock(LOCK_KEY_PREFIX
                + record.getBizType() + ":" + record.getBizNo());
        boolean locked = false;
        try {
            // 等待 0 秒: 多实例争锁时立即放弃, 该记录由抢到锁的实例处理
            locked = lock.tryLock(0, LOCK_LEASE_SECONDS, TimeUnit.SECONDS);
            if (!locked) {
                log.info("存证记录已被其它实例加锁, 本轮跳过, bizType : {}, bizNo : {}", record.getBizType(), record.getBizNo());
                return false;
            }
            doProcess(record);
            return true;
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            log.warn("存证分布式锁等待被中断, bizType : {}, bizNo : {}", record.getBizType(), record.getBizNo(), e);
            return false;
        } catch (Exception e) {
            log.error("上链存证失败, id : {}, bizType : {}, bizNo : {}",
                    record.getId(), record.getBizType(), record.getBizNo(), e);
            markFail(record.getId(), e.getMessage());
            return false;
        } finally {
            if (locked && lock.isLocked() && lock.isHeldByCurrentThread()) {
                lock.unlock();
            }
        }
    }


    /**
     * 单条上链编排 (调用方已持分布式锁): 链上预查 → 提交上链 → 事务提交
     *
     * <p>费用已在扣费段扣过并落 fee_cent, 本编排零动账;
     * 失败由 process 内聚 markFail 计数推进, 全程不再扣费</p>
     *
     * @param record 上链中记录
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
     * 事务提交上链结果: 回填 SUCCESS 与 节点后置(业务表冗余)原子生效
     *
     * <p>用编程式事务: 上链为不可回滚的外部调用, 必须先于事务完成;
     * 事务只包本地回填与业务冗余两写。失败由调用方 markFail 计数重试,
     * 重试经链上预查短路不会重复上链; onSuccess 实现仍须幂等(at-least-once)</p>
     *
     * @param record      已上链成功的记录
     * @param contentHash 内容摘要 hash
     * @param chainTxHash 链上交易 hash (伪存证为 null)
     */
    private void commitSuccess(BlockEvidenceDTO record, String contentHash, String chainTxHash) {
        TransactionTemplate transactionTemplate = new TransactionTemplate(transactionManager);
        transactionTemplate.execute(status -> {
            evidenceRepository.updateResult(record.getId(), contentHash, chainTxHash);
            // 回填内存对象使 record 与库内行一致, 节点 onSuccess 可读取链上结果
            record.setContentHash(contentHash);
            record.setChainTxHash(chainTxHash);
            record.setEvidenceState(EvidenceStateEnum.SUCCESS);
            dispatchOnSuccess(record);
            return true;
        });
        publishOnChainEvent(record);
        log.info("上链存证完成, id : {}, bizType : {}, bizNo : {}, evidenceNo : {}",
                record.getId(), record.getBizType(), record.getBizNo(), record.getEvidenceNo());
    }

    /**
     * 事务提交后投递上链成功事件 (BI 统计口径)
     *
     * <p>放在事务外: 消费者不能早于提交读到回填结果; MQUtil.send 内部已吞异常只 log,
     * 发送失败不阻断上链结果, BI 侧按 eventId 幂等可重放补数</p>
     *
     * @param record 已回填 SUCCESS 的记录
     */
    private void publishOnChainEvent(BlockEvidenceDTO record) {
        MQUtil.send(MQ.Tag.BLOCKCHAIN_ON, new BlockchainOnChainEvent(
                record.getAccountId(), record.getId(), record.getBizType().getCode(), LocalDateTime.now()));
        log.info("上链成功事件已投递, tag : {}, id : {}, accountId : {}, bizType : {}",
                MQ.Tag.BLOCKCHAIN_ON, record.getId(), record.getAccountId(), record.getBizType());
    }

    /**
     * 投递存证核验事件 (BI 统计口径, 通过/拦截共用)
     *
     * <p>核验为查询动作无事务边界, 直接同步发送; MQUtil.send 内部已吞异常只 log,
     * 失败不阻断核验主流程。渠道按登录身份解析: 平台侧走监管审计, 其余按供应商核验;
     * 扫码/API 渠道待对应入口落地后在此扩展</p>
     *
     * @param record 核验目标记录
     * @param result 核验结果码 (1 通过 / 2 异常拦截)
     */
    private void publishVerifyEvent(BlockEvidenceDTO record, int result) {
        int channel = isPlatform() ? VERIFY_CHANNEL_PLATFORM : VERIFY_CHANNEL_SUPPLIER;
        MQUtil.send(MQ.Tag.BLOCKCHAIN_VERIFY, new BlockchainVerifyEvent(
                record.getAccountId(), record.getId(), channel, result, LocalDateTime.now()));
        log.info("存证核验事件已投递, tag : {}, id : {}, accountId : {}, channel : {}, result : {}",
                MQ.Tag.BLOCKCHAIN_VERIFY, record.getId(), record.getAccountId(), channel, result);
    }

    /**
     * 按业务类型路由节点后置处理 (业务表冗余上链信息)
     *
     * @param record 已回填 SUCCESS 的记录
     */
    private void dispatchOnSuccess(BlockEvidenceDTO record) {
        EvidenceBizType bizType = record.getBizType();
        evidenceNodeDispatcher.route(bizType.getEvent()).ifPresentOrElse(
                handler -> handler.onSuccess(record),
                () -> log.warn("节点后置处理无对应 handler(实现类已下线?), event : {}, id : {}", bizType.getEvent(), record.getId()));
    }

    /**
     * 解析本条记录的上链费用 (扣费段调用, 金额落 fee_cent 供终态退款)
     *
     * <p>仅受配置管控场景收费, 取平台配置单价(分); 未收录场景/未配置价格/价格 0 = 免费上链返回 null;
     * 无法定位扣费账户(accountId 空)按免费上链放行, 不阻断存量记录</p>
     *
     * @param record 待上链记录
     * @return 费用 (分); 免费上链返回 null
     */
    private Long resolveFee(BlockEvidenceDTO record) {
        BlockchainConfigVO platformConfig = blockchainConfigApi.queryConfig();
        if (!platformConfig.controlled(record.getBizType())) {
            return null;
        }
        Long chainPrice = platformConfig.getChainPrice();
        if (chainPrice == null || chainPrice <= 0) {
            return null;
        }
        if (record.getAccountId() == null) {
            log.warn("记录缺扣费账户, 按免费上链放行, id : {}, bizType : {}, bizNo : {}",
                    record.getId(), record.getBizType(), record.getBizNo());
            return null;
        }
        return chainPrice;
    }

    /**
     * 构建上链 meta (追溯定位字段)
     *
     * <p>meta 与 contentHash 是唯一上链内容(原文不上链), 故三件套自包含:
     * 数值码 + 枚举名 + 事件键, 脱离代码字典亦可读; 未知码只落数值不阻断上链</p>
     *
     * @param record 待上链记录
     * @return meta JSON 串
     */
    private String buildMeta(BlockEvidenceDTO record) {
        EvidenceBizType bizType = record.getBizType();
        JSONObject meta = new JSONObject().set("bizType", bizType == null ? null : bizType.getCode());
        if (bizType != null) {
            meta.set("bizNode", bizType.name()).set("event", bizType.getEvent());
        }
        return meta.toString();
    }

    @Override
    public void markFail(Long id, String reason) {
        BlockEvidenceDTO record = evidenceRepository.findById(id);
        boolean reachLimit = record != null && record.getRetryCount() != null
                && record.getRetryCount() + 1 >= BlockchainEvidenceProperties.maxRetry;
        EvidenceStateEnum nextState = reachLimit
                ? EvidenceStateEnum.FAIL
                : EvidenceStateEnum.CHAINING;
        boolean updated = evidenceRepository.updateRetry(id, reason, nextState);
        // 终态迁移成功才退款: 守卫重复退款(并发/重入下 updateRetry 条件更新只有一方命中)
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
        BlockEvidenceDTO record = evidenceRepository.findById(id);
        if (record == null) {
            throw new BusinessException(BaseErrorCode.PARAM, "存证记录不存在");
        }
        // 非平台仅可重试自己链账户的记录 (越权与不存在同文案防探测); 先于 tryLock, 越权请求不消耗分布式锁
        checkOwn(record);
        RLock lock = redissonClient.getLock(LOCK_KEY_PREFIX + record.getBizType() + ":" + record.getBizNo());
        boolean locked = false;
        try {
            locked = lock.tryLock(0, LOCK_LEASE_SECONDS, TimeUnit.SECONDS);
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
     * <p>不走 CHAINING 间态, 状态由 FAIL 直落 SUCCESS。扣费与本地回填同处外层数据库事务
     * ({@code purseDeduct} 为本地 REQUIRED, 加入调用方事务): 上链提交失败抛业务异常统一回滚,
     * 扣款随事务一并冲销, 无需返还; 记录保持原 FAIL(可再次手动重试), 失败原因不落库仅回传前端。
     * 扣费单号加 -MR 后缀: 原存证编号已被自动扣费段占用, 同号再扣会被财务域查重拦截</p>
     *
     * @param record 请求时点读出的记录 (锁内以复核结果为准)
     */
    private void doManualRetry(BlockEvidenceDTO record) {
        BlockEvidenceDTO current = evidenceRepository.findById(record.getId());
        if (current == null || current.getEvidenceState() != EvidenceStateEnum.FAIL) {
            throw new BusinessException(BaseErrorCode.PARAM, "仅上链失败记录可重新上链");
        }
        Long feeCent = current.getFeeCent();
        if (feeCent != null && !chainAccountApi.deductFee(current.getAccountId(), current.getAccountType(),
                feeCent, retryBizNo(current.getEvidenceNo()), current.getBizType().getDesc())) {
            throw new BusinessException(BaseErrorCode.EXECUTE, FAIL_REASON_INSUFFICIENT);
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
     * 手动重试扣费业务单号: 存证编号加 -MR 后缀
     *
     * <p>财务域按 bizNo + alterType 查重, 自动扣费段已用原编号落过出账流水,
     * 同号再扣会被"重复的动账请求"拦截; 手动重试扣费随外层事务提交, 失败回滚不留流水,
     * 成功即 SUCCESS 终态, 固定后缀不产生第二条已提交流水</p>
     *
     * @param evidenceNo 存证编号
     * @return 手动重试扣费单号
     */
    private String retryBizNo(String evidenceNo) {
        return evidenceNo + "-MR";
    }

    @Override
    public EvidenceVerifyDTO verify(Long id) {
        BlockEvidenceDTO record = evidenceRepository.findById(id);
        if (record == null) {
            throw new BusinessException(BaseErrorCode.PARAM, "存证记录不存在");
        }
        // 非平台仅可核验自己链账户的记录 (越权与不存在同文案防探测); 先于核验历史/链回查副作用
        checkOwn(record);
        // 已核验记录核验 = 查询语义: 直接回显卡片字段, 不回查链不改状态
        if (record.getEvidenceState() == EvidenceStateEnum.VERIFIED) {
            evidenceRepository.saveVerifyLog(record);
            publishVerifyEvent(record, VERIFY_RESULT_PASS);
            return assembleVerifyResult(record);
        }
        if (record.getEvidenceState() != EvidenceStateEnum.SUCCESS) {
            throw new BusinessException(BaseErrorCode.PARAM, "仅已上链记录可核验");
        }
        if (StrUtil.isBlank(record.getChainTxHash())) {
            throw new BusinessException(BaseErrorCode.PARAM, "记录缺少链上交易 hash, 无法核验");
        }
        // 链上回查: 未查到或与本地回执不一致都视为核验不通过, 记录保持已上链
        String chainTxHash = evidenceSubmitApi.queryChainTxHash(record.getBizType(), record.getEvidenceNo()).orElse(null);
        if (chainTxHash == null) {
            publishVerifyEvent(record, VERIFY_RESULT_BLOCKED);
            throw new BusinessException(BaseErrorCode.CUSTOM, "核验失败: 链上未查到该存证");
        }
        if (!record.getChainTxHash().equals(chainTxHash)) {
            log.error("链上核验 hash 不一致, id : {}, evidenceNo : {}, 本地 : {}, 链上 : {}",
                    record.getId(), record.getEvidenceNo(), record.getChainTxHash(), chainTxHash);
            publishVerifyEvent(record, VERIFY_RESULT_BLOCKED);
            throw new BusinessException(BaseErrorCode.CUSTOM, "核验失败: 链上交易与本地回执不一致");
        }
        // CAS 守卫 SUCCESS: 并发核验只有一方推进, 落空视为已被核验, 同样按查询回显
        // 状态推进 + 核验历史两写包同一事务, 避免中断留下已 VERIFIED 而历史缺失;
        // 链上回查是外部调用不进事务(与 commitSuccess 同风格, 事务只包本地两写)
        TransactionTemplate transactionTemplate = new TransactionTemplate(transactionManager);
        transactionTemplate.execute(status -> {
            evidenceRepository.markVerified(record.getId());
            evidenceRepository.saveVerifyLog(record);
            return true;
        });
        publishVerifyEvent(record, VERIFY_RESULT_PASS);
        return assembleVerifyResult(record);
    }

    @Override
    public List<BlockEvidenceDTO> listRecentChained() {
        return evidenceRepository.listRecentChained(RECENT_LIMIT, SecurityUtils.getAccountId(), loginAccountType());
    }

    @Override
    public List<EvidenceVerifyLogDTO> listRecentVerifyLogs() {
        return evidenceRepository.listRecentVerifyLogs(RECENT_LIMIT, SecurityUtils.getAccountId(), loginAccountType());
    }

    /**
     * 登录身份 → 链账户客户类型 (0会员 1供应商 2渠道商 3快快通渠道商)
     *
     * <p>身份未映射(如平台侧无身份)返回 null, 查询仅按 accountId 圈定</p>
     */
    private Integer loginAccountType() {
        PurseEnum.User user = PurseEnum.User.getByRole(SecurityUtils.getIdentity());
        return user == null ? null : user.getCode();
    }

    /**
     * 当前登录人是否平台侧 (平台管理员/平台员工)
     *
     * <p>identity 为 null (无登录态/无身份) 按非平台处理 —— retry 涉及扣费, 宁可拒不可放</p>
     */
    private boolean isPlatform() {
        AccountEnum.Identity identity = SecurityUtils.getIdentity();
        return identity == AccountEnum.Identity.PLATFORM || identity == AccountEnum.Identity.EMP;
    }

    /**
     * 归属校验: 非平台仅可操作自己链账户的记录
     *
     * <p>只按 accountId 圈定, accountType 不参与; 越权统一报「存证记录不存在」防 id 探测,
     * record 为空与越权同文案, 调用点的空判可交由本方法一并覆盖</p>
     *
     * @param record 目标记录 (findById 结果, 可为 null)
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
     * 组装核验结果 (本地记录直出, 链侧扩展字段联调后补)
     *
     * <p>区块高度待 CKC 查询响应解析后映射; 存证主体名称数据源未接, 本期留空;
     * 链名称按存证介质静态映射</p>
     *
     * @param record 已上链/已核验记录
     * @return 核验结果
     */
    private EvidenceVerifyDTO assembleVerifyResult(BlockEvidenceDTO record) {
        EvidenceVerifyDTO result = new EvidenceVerifyDTO();
        result.setEvidenceNo(record.getEvidenceNo());
        result.setBizTypeDesc(record.getBizType() == null ? null : record.getBizType().getDesc());
        result.setContentHash(record.getContentHash());
        result.setChainTxHash(record.getChainTxHash());
        result.setEvidenceTime(record.getEvidenceTime());
        result.setChainName(record.getClientId() == null ? null : CHAIN_NAMES.get(record.getClientId()));
        return result;
    }

    @Override
    public IPage<BlockEvidenceDTO> pageByQuery(EvidenceQuery query) {
        if (!isPlatform()) {
            Long accountId = SecurityUtils.getAccountId();
            if (accountId == null) {
                // 无登录态: 不允许查任何数据, 回空分页 (getLw 的 notEmptyEq 对 null 不拼条件, 不可放行到 DAO)
                return new Page<>(query.getPageNo(), query.getPageSize(), 0);
            }
            // 非平台强制圈定自己的链账户: 整体覆写 accountIdList, 防 @RequestBody 自带 accountId 注入越权
            query.setAccountIdList(List.of(accountId));
        }
        // 平台分支不触碰 query, 原样透传
        return evidenceRepository.pageByQuery(query);
    }

    /**
     * 生成存证编号 {@code CKC-{yyyyMMdd}-{雪花ID36进制}}
     *
     * <p>日期段人可读; 序号段为雪花 ID 的 36 进制串(双射变换, 唯一性无损, 可反解回数字),
     * 较十进制 19 位缩至约 12 位, 与 {@code EvidenceFacadeImpl} 落同一列同规则</p>
     *
     * @return 存证编号
     */
    private String generateEvidenceNo() {
        return StrUtil.format("{}-{}-{}", EVIDENCE_NO_PREFIX,
                DateUtil.format(LocalDateTime.now(), "yyyyMMdd"),
                Long.toString(SnowflakeGenerator.getSnowflakeId(), Character.MAX_RADIX));
    }
}
