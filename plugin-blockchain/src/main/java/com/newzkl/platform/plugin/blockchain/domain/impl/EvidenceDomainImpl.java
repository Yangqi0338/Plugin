package com.newzkl.platform.plugin.blockchain.domain.impl;

import cn.hutool.core.util.StrUtil;
import cn.hutool.crypto.SecureUtil;
import cn.hutool.json.JSONObject;
import com.baomidou.mybatisplus.core.metadata.IPage;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.newzkl.platform.base.common.core.mq.infrastructure.utils.MQUtil;
import com.newzkl.platform.base.common.core.mq.model.constant.MQ;
import com.newzkl.platform.plugin.blockchain.domain.EvidenceDomain;
import com.newzkl.platform.plugin.blockchain.domain.EvidenceNoGenerator;
import com.newzkl.platform.plugin.blockchain.domain.adapt.repository.CertificateRepository;
import com.newzkl.platform.plugin.blockchain.domain.adapt.repository.EvidenceRepository;
import com.newzkl.platform.plugin.blockchain.domain.adapt.api.ChainAccountApi;
import com.newzkl.platform.plugin.blockchain.domain.adapt.api.EvidenceSubmitApi;
import com.newzkl.platform.plugin.blockchain.domain.adapt.api.EvidenceSubmitResult;
import com.newzkl.platform.plugin.blockchain.domain.adapt.api.BlockchainConfigApi;
import com.newzkl.platform.plugin.blockchain.config.BlockchainEvidenceProperties;
import com.newzkl.platform.plugin.blockchain.facade.model.BlockchainConfigVO;
import com.newzkl.platform.plugin.blockchain.model.dto.BlockEvidenceDTO;
import com.newzkl.platform.plugin.blockchain.model.dto.EvidenceVerifyDTO;
import com.newzkl.platform.plugin.blockchain.model.dto.EvidenceVerifyLogDTO;
import com.newzkl.platform.base.common.ddd.model.enums.blockchain.BlockchainEnum.BizType;
import com.newzkl.platform.plugin.blockchain.model.event.BlockchainOnChainEvent;
import com.newzkl.platform.plugin.blockchain.model.event.BlockchainVerifyEvent;
import com.newzkl.platform.plugin.blockchain.model.enums.DeductResult;
import com.newzkl.platform.plugin.blockchain.model.query.EvidenceQuery;
import com.newzkl.platform.plugin.blockchain.model.update.EvidenceUpdate;
import com.newzkl.platform.base.common.ddd.model.enums.blockchain.BlockchainEnum.State;
import com.newzkl.platform.base.common.ddd.model.enums.blockchain.BlockchainEnum.VerifyChannel;
import com.newzkl.platform.base.common.ddd.model.enums.blockchain.BlockchainEnum.VerifyResult;
import com.newzkl.platform.base.common.core.model.exception.BaseErrorCode;
import com.newzkl.platform.base.common.core.model.exception.BusinessException;
import com.newzkl.platform.base.common.core.model.exception.PlatformException;
import com.newzkl.platform.base.common.core.redis.aspect.DistributedLock;
import com.newzkl.platform.base.common.core.redis.utils.RedisUtil;
import com.newzkl.platform.base.common.ddd.model.vo.ChainVO;
import com.newzkl.platform.base.common.ddd.model.vo.ChainVOBuilder;
import com.newzkl.platform.base.common.ddd.model.auth.SecurityUtils;
import com.newzkl.platform.base.common.ddd.model.enums.account.AccountEnum;
import com.newzkl.platform.base.common.ddd.model.enums.finance.PurseEnum;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.apache.rocketmq.client.producer.SendResult;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.dao.DuplicateKeyException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.transaction.support.TransactionTemplate;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.Collection;
import java.util.HashMap;
import java.util.LinkedHashSet;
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
    private static final String LOCK_HELD_MSG = "存证记录处理中";
    /**
     * 扣次数失败落库文案
     */
    private static final String FAIL_REASON_INSUFFICIENT = "上链失败: 上链次数不足, 请购买套餐后重试";

    /**
     * 扣次失败落库文案
     */
    private static final String FAIL_REASON_DEDUCT_UNKNOWN = "扣次动账结果未知, 待对账确认后人工处理";

    /**
     * 存证展示 hash 缓存 key 前缀 (hash 结构, field=bizNo, 只缓存上链成功记录)
     */
    private static final String VIEW_CACHE_KEY = "blockchain:evidence:view:";

    /**
     * 订单上链数据节点集合 (含确认收货共 5 节点; 结算节点渠道商归属落 CHANNEL_SETTLE,
     * ORDER_SETTLE 为供应商归属, 一并纳入为归属切换留口)
     */
    private final EvidenceRepository evidenceRepository;

    private final EvidenceSubmitApi evidenceSubmitApi;

    private final EvidenceNoGenerator evidenceNoGenerator;

    private final EvidenceNodeDispatcher evidenceNodeDispatcher;

    private final BlockchainConfigApi blockchainConfigApi;

    private final ChainAccountApi chainAccountApi;

    private final CertificateRepository certificateRepository;

    private final ObjectProvider<EvidenceDomainImpl> self;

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
     * 发送前幂等落一条待上链记录
     */
    @Override
    public boolean preEvidence(BlockEvidenceDTO record) {
        String clientId = evidenceSubmitApi.clientId();
        record.setClientId(clientId);
        record.setContentHash(SecureUtil.sha256(record.getSummary()));
        // 证书类型存证: 证书编号与摘要哈希同源 (唯一落值点, 核验/展示按 cert_no 读取)
        if (record.getBizType() == BizType.CERTIFICATE_ISSUE) {
            record.setCertNo(record.getContentHash());
        }
        record.setEvidenceNo(evidenceNoGenerator.generate(clientId));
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
     * MQ 同步发送前钩子实现: 按事件键分发组装, 逐条幂等落库并计数
     */
    @Override
    public int interceptMessageSend(String tag, String message) {
        int inserted = 0;
        for (BlockEvidenceDTO record : evidenceNodeDispatcher.build(tag, message)) {
            if (preEvidence(record)) {
                inserted++;
            } else {
                log.debug("存证记录已存在(重发幂等), bizType : {}, bizNo : {}, accountType : {}",
                        record.getBizType(), record.getBizNo(), record.getAccountType());
            }
        }
        return inserted;
    }

    /**
     * 扣次段: 扫描待上链记录逐条加锁推进
     *
     * @return 本轮扫到并处理的记录条数
     */
    @Override
    public int processCharge() {
        EvidenceQuery query = new EvidenceQuery();
        query.setEvidenceState(State.WAIT);
        query.resetQueryList(BlockchainEvidenceProperties.batchSize);
        List<BlockEvidenceDTO> records = evidenceRepository.pageByQuery(query).getRecords();
        for (BlockEvidenceDTO record : records) {
            try {
                self.getObject().chargeOne(record);
            } catch (PlatformException e) {
                if (!LOCK_HELD_MSG.equals(e.getMessage())) {
                    throw e;
                }
                log.info("存证记录已被其它实例加锁, 本轮跳过扣次, bizType : {}, bizNo : {}",
                        record.getBizType(), record.getBizNo());
            }
        }
        return records.size();
    }

    /**
     * 单条扣次数 (锁内)
     */
    @DistributedLock(key = "'blockchain:evidence:' + #record.id", waitTime = 0, leaseTime = 60, errorMsg = LOCK_HELD_MSG)
    public void chargeOne(BlockEvidenceDTO record) {
        // 判定本条是否扣上链次数 (受控场景且记录有扣次账户), 不落库不持久化扣减标记
        boolean charge = shouldCharge(record);
        if (!evidenceRepository.update(new EvidenceUpdate().setId(record.getId())
                .setExpect(State.WAIT).setTarget(State.CHAINING))) {
            return;
        }
        if (!charge) {
            return;
        }
        DeductResult deducted = chainAccountApi.deductTimes(record.getAccountId(), record.getAccountType(), 1,
                record.getEvidenceNo(), purseRemark(record));
        if (deducted == DeductResult.SUCCESS) {
            return;
        }
        boolean unknown = deducted == DeductResult.UNKNOWN;
        evidenceRepository.update(new EvidenceUpdate().setId(record.getId())
                .setTarget(State.FAIL)
                .setFailReason(unknown ? FAIL_REASON_DEDUCT_UNKNOWN : FAIL_REASON_INSUFFICIENT)
                .setCountRetry(!unknown));
        log.info("扣链账户次数失败, 记录置上链失败, id : {}, evidenceNo : {}, accountId : {}, result : {}",
                record.getId(), record.getEvidenceNo(), record.getAccountId(), deducted);
    }

    /**
     * 判定记录是否走扣次链路: 受控场景且记录有扣次账户, 每条固定扣1次
     *
     * <p>扣减量恒定不落库, 扣次/返还/手动重试三处均按本判定实时推断是否扣过;
     * 平台配置在扣次与返还之间切换开关时存在个别口径漂移, 场景开关低频操作可接受</p>
     *
     * @param record 存证记录
     * @return true 走扣次链路
     */
    private boolean shouldCharge(BlockEvidenceDTO record) {
        BlockchainConfigVO platformConfig = blockchainConfigApi.queryConfig();
        if (!platformConfig.controlled(record.getBizType())) {
            return false;
        }
        if (record.getAccountId() == null) {
            log.warn("记录缺扣次账户, 按免费上链放行, id : {}, bizType : {}, bizNo : {}",
                    record.getId(), record.getBizType(), record.getBizNo());
            return false;
        }
        return true;
    }

    /**
     * 上链段: 扫描上链中记录逐条加锁提交上链
     *
     * @return 本轮扫到并处理的记录条数
     */
    @Override
    public int processOnChain() {
        EvidenceQuery query = new EvidenceQuery();
        query.setEvidenceState(State.CHAINING);
        query.resetQueryList(BlockchainEvidenceProperties.batchSize);
        List<BlockEvidenceDTO> records = evidenceRepository.pageByQuery(query).getRecords();
        for (BlockEvidenceDTO record : records) {
            try {
                self.getObject().onChainOne(record);
            } catch (PlatformException e) {
                // 锁切面抛的占用异常按跳过处理, 不得落入 markFail (会误置失败且终态下有重复返还风险)
                if (!LOCK_HELD_MSG.equals(e.getMessage())) {
                    throw e;
                }
                log.info("存证记录已被其它实例加锁, 本轮跳过上链, bizType : {}, bizNo : {}", record.getBizType(), record.getBizNo());
            } catch (Exception e) {
                log.error("上链存证失败, id : {}, bizType : {}, bizNo : {}", record.getId(), record.getBizType(), record.getBizNo(), e);
                boolean reachLimit = record.getRetryCount() != null && record.getRetryCount() + 1 >= BlockchainEvidenceProperties.maxRetry;
                State nextState = reachLimit ? State.FAIL : State.CHAINING;
                boolean updated = evidenceRepository.update(new EvidenceUpdate().setId(record.getId())
                        .setTarget(nextState).setFailReason(e.getMessage()).setCountRetry(true));
                // 终态迁移成功才返还次数: 守卫重复返还(并发/重入下 update 条件更新只有一方命中);
                // 是否扣过按 shouldCharge 实时推断, 返还量恒为每条扣减量
                if (reachLimit && updated && shouldCharge(record)) {
                    chainAccountApi.refundTimes(record.getAccountId(),
                            record.getAccountType(), 1, record.getEvidenceNo(), purseRemark(record));
                }
            }
        }
        return records.size();
    }

    /**
     * 单条上链 (锁内): 锁由注解接管, key 按 id 与 verify/manualRetry 共享 key 空间;
     * 供扫描循环经自代理调用, 同类直接自调用切面不生效
     */
    @DistributedLock(key = "'blockchain:evidence:' + #record.id", waitTime = 0, leaseTime = 60, errorMsg = LOCK_HELD_MSG)
    public void onChainOne(BlockEvidenceDTO record) {
        // 复用创建时落的摘要 hash, 保证链侧提交值与库内一致; 存量 NULL 行兜底现算
        String contentHash = StrUtil.isNotBlank(record.getContentHash())
                ? record.getContentHash()
                : SecureUtil.sha256(record.getSummary());
        // 链上预查: 上次提交成功但本地未回填的中断窗口, 直接取回交易 hash 不重复上链 (预查路径无区块高度)
        String chainTxHash = evidenceSubmitApi.queryChainTxHash(record.getBizType(), record.getEvidenceNo()).orElse(null);
        Long blockHeight = null;
        if (chainTxHash == null) {
            EvidenceSubmitResult submitted = evidenceSubmitApi.submit(record.getBizType(), record.getEvidenceNo(), contentHash, buildMeta(record));
            chainTxHash = submitted.getChainTxHash();
            blockHeight = submitted.getBlockHeight();
        }

        onChainSuccess(record, contentHash, chainTxHash, blockHeight);
    }

    /**
     * 事务提交上链结果: 回填 SUCCESS 与节点后置(业务表冗余)原子生效
     */
    private void onChainSuccess(BlockEvidenceDTO record, String contentHash, String chainTxHash, Long blockHeight) {
        TransactionTemplate transactionTemplate = new TransactionTemplate(transactionManager);
        transactionTemplate.execute(status -> {
            evidenceRepository.update(EvidenceUpdate.success(record.getId(), contentHash, chainTxHash, blockHeight));
            writeBackCertificate(record);
            // 回填内存对象使 record 与库内行一致, 节点 onChainSuccess 可读取链上结果
            record.setContentHash(contentHash);
            record.setChainTxHash(chainTxHash);
            record.setBlockHeight(blockHeight);
            record.setEvidenceState(State.SUCCESS);
            // 事件投递须在事务体内经 MQUtil.send 登记, 框架统一在事务提交后投递;
            sendOnChainEvent(record);
            return true;
        });
        log.info("上链存证完成, id : {}, bizType : {}, bizNo : {}, evidenceNo : {}", record.getId(),
                record.getBizType(), record.getBizNo(), record.getEvidenceNo());
    }

    /**
     * 证书编号回写 (证书类型存证上链成功即回写: 证书编号=存证编号, 证书处理状态转已持有)
     *
     * <p>与存证 SUCCESS 同事务生效; 回写 0 行 (记录不存在/已未通过等) 只记 ERROR 不抛——
     * 存证是权威数据, 证书表为展示冗余, 不阻断存证成功; 重复回调 CAS 不命中幂等无害</p>
     *
     * @param record 上链成功的存证记录
     */
    private void writeBackCertificate(BlockEvidenceDTO record) {
        if (record.getBizType() != BizType.CERTIFICATE_ISSUE) {
            return;
        }
        Long certId = parseCertId(record.getBizNo());
        if (certId == null) {
            log.error("证书存证 bizNo 非法, 证书编号回写跳过, id : {}, bizNo : {}", record.getId(), record.getBizNo());
            return;
        }
        boolean updated = certificateRepository.writeBackCertNo(certId, record.getEvidenceNo());
        if (!updated) {
            log.error("证书编号回写未命中 (证书不存在或状态非申请中), certId : {}, evidenceNo : {}",
                    certId, record.getEvidenceNo());
        }
    }

    /**
     * 存证 bizNo 解析证书 id (非数字返回 null)
     */
    private Long parseCertId(String bizNo) {
        if (StrUtil.isBlank(bizNo)) {
            return null;
        }
        try {
            return Long.valueOf(bizNo);
        } catch (NumberFormatException e) {
            return null;
        }
    }

    /**
     * 登记上链成功事件投递 (BI 统计口径; 须在事务体内调用, 框架于事务提交后统一投递)
     *
     * <p>MQUtil.send 落库失败吞异常返回 null, 此处判空补 BI 口径缺失日志;
     * 提交后投递失败由框架回写 WAIT, 本地消息表补偿任务兜底重发</p>
     */
    private void sendOnChainEvent(BlockEvidenceDTO record) {
        SendResult sendResult = MQUtil.send(MQ.Tag.BLOCKCHAIN_ON, new BlockchainOnChainEvent(
                record.getAccountId(), record.getAccountType(), record.getId(), record.getBizType(), LocalDateTime.now(),
                record.getBizNo(), record.getSubject(), record.getBlockHeight(), record.getStoreId()));
        if (sendResult == null) {
            log.error("上链成功事件登记失败, BI 口径缺失, id : {}, evidenceNo : {}", record.getId(), record.getEvidenceNo());
            return;
        }
        log.info("上链成功事件已投递, tag : {}, id : {}, accountType : {}, accountId : {}, bizType : {}",
                MQ.Tag.BLOCKCHAIN_ON, record.getId(), record.getAccountType(), record.getAccountId(), record.getBizType());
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
     * 手动重新上链
     */
    @Transactional(rollbackFor = Exception.class)
    @Override
    public void manualRetry(Long id) {
        BlockEvidenceDTO record = evidenceRepository.find(id, null, null, null);
        if (record == null) throw new BusinessException(BaseErrorCode.PARAM, "存证记录不存在");
        // 非平台仅可重试自己链账户的记录 (越权与不存在同文案防探测)
        checkOwn(record);
        // 手动重试
        doManualRetry(record);
    }

    /**
     * 手动重新上链单条编排 (调用方已持分布式锁): 锁内复核 → 扣次数 → 上链 → 回填
     */
    private void doManualRetry(BlockEvidenceDTO record) {
        BlockEvidenceDTO current = evidenceRepository.find(record.getId(), null, null, null);
        if (current == null || current.getEvidenceState() != State.FAIL) {
            throw new BusinessException(BaseErrorCode.PARAM, "仅上链失败记录可重新上链");
        }
        if (FAIL_REASON_DEDUCT_UNKNOWN.equals(current.getFailReason())) {
            // 动账结果未知时是否已扣次数无法确定, -MR 换号再扣会绕开财务域按 bizNo 查重有重复扣减风险, 只能对账后人工处理
            throw new BusinessException(BaseErrorCode.EXECUTE, "扣次动账结果未知, 请先对账确认, 勿重复上链");
        }
        if (shouldCharge(current) && chainAccountApi.deductTimes(current.getAccountId(), current.getAccountType(),
                1, retryBizNo(current.getEvidenceNo()), purseRemark(current)) != DeductResult.SUCCESS) {
            throw new BusinessException(BaseErrorCode.EXECUTE, FAIL_REASON_INSUFFICIENT);
        }
        try {
            self.getObject().onChainOne(record);
        } catch (Exception e) {
            // 扣次随外层事务回滚冲销, 不返还; 记录保持 FAIL, 原因仅回传前端不落库
            log.error("手动重新上链失败, 事务回滚, id : {}, evidenceNo : {}", current.getId(), current.getEvidenceNo(), e);
            throw new BusinessException(BaseErrorCode.EXECUTE, "重新上链失败: " + e.getMessage());
        }
    }

    /**
     * 手动重试扣次业务单号: 存证编号加 -MR 后缀 (原编号已被自动扣次段占用, 同号再扣被财务域查重拦截)
     */
    private String retryBizNo(String evidenceNo) {
        return evidenceNo + "-MR";
    }

    /**
     * 链账户流水备注: 关联单号 + 存证编号, 随钱包流水 remark 落库, 前端备注列直接展示
     */
    private String purseRemark(BlockEvidenceDTO record) {
        return StrUtil.format("关联单号: {}, 存证编号: {}", record.getBizNo(), record.getEvidenceNo());
    }

    /**
     * 核验存证
     */
    @DistributedLock(key = "'blockchain:evidence:' + #id", waitTime = 0, leaseTime = 60, errorMsg = "核验处理中, 请勿重复提交")
    @Override
    public EvidenceVerifyDTO verify(Long id) {
        BlockEvidenceDTO record = evidenceRepository.find(id, null, null, null);
        if (record == null) {
            throw new BusinessException(BaseErrorCode.PARAM, "存证记录不存在");
        }
        // 非平台仅可核验自己链账户的记录 (越权与不存在同文案防探测), 先于核验历史/链回查副作用
        checkOwn(record);

        return doVerify(record);
    }

    /**
     * 按编号核验存证 (存证编号/证书编号单字段自适应, 未命中文案与越权一致防探测)
     */
    @DistributedLock(key = "'blockchain:evidence:no:' + #no", waitTime = 0, leaseTime = 60, errorMsg = "核验处理中, 请勿重复提交")
    @Override
    public EvidenceVerifyDTO verifyByNo(String no) {
        if (StrUtil.isBlank(no)) {
            throw new BusinessException(BaseErrorCode.PARAM, "编号不能为空");
        }
        BlockEvidenceDTO record = evidenceRepository.findByEvidenceNo(no);
        if (record == null) {
            record = evidenceRepository.findByCertNo(no);
        }
        // 非平台仅可核验自己链账户的记录 (越权与不存在同文案防探测), 先于核验历史/链回查副作用
        checkOwn(record);

        return doVerify(record);
    }

    /**
     * 核验单条编排 (调用方已持分布式锁)
     */
    private EvidenceVerifyDTO doVerify(BlockEvidenceDTO record) {        // 已核验记录核验 = 查询语义: 直接回显卡片字段, 不回查链不改状态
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

        // verify 无外层 @Transactional, execute 返回即已提交, 此处发送等价提交后投递
        publishVerifyEvent(record, VerifyResult.PASS);

        return assembleVerifyResult(record);
    }


    /**
     * 投递存证核验事件 (BI 统计口径, 通过/拦截共用; 渠道按登录身份映射, 未映射身份按供应商核验兜底)
     */
    private void publishVerifyEvent(BlockEvidenceDTO record, VerifyResult result) {
        VerifyChannel channel = verifyChannelOfLogin();
        MQUtil.send(MQ.Tag.BLOCKCHAIN_VERIFY, new BlockchainVerifyEvent(
                record.getAccountId(), record.getId(), channel, result, LocalDateTime.now(),
                record.getBizNo(), record.getEvidenceNo(), record.getBizType(), record.getStoreId(),
                record.getAccountType()));
        log.info("存证核验事件已投递, tag : {}, id : {}, accountId : {}, channel : {}, result : {}",
                MQ.Tag.BLOCKCHAIN_VERIFY, record.getId(), record.getAccountId(), channel, result);
    }

    /**
     * 按登录身份解析核验渠道 (平台/员工走监管审计, 供应商/渠道商各走己方渠道, 其余按供应商核验兜底)
     */
    private VerifyChannel verifyChannelOfLogin() {
        AccountEnum.Identity identity = SecurityUtils.getIdentity();
        if (identity == AccountEnum.Identity.PLATFORM || identity == AccountEnum.Identity.EMP) {
            return VerifyChannel.PLATFORM;
        }
        if (identity == AccountEnum.Identity.CHANNEL) {
            return VerifyChannel.CHANNEL;
        }
        return VerifyChannel.SUPPLIER;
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
     * 当前登录人是否平台侧 (identity 为 null 按非平台处理, 涉扣次宁可拒不可放)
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
     * 组装核验结果 (本地记录直出, 链名称取自介质客户端)
     */
    private EvidenceVerifyDTO assembleVerifyResult(BlockEvidenceDTO record) {
        EvidenceVerifyDTO result = new EvidenceVerifyDTO();
        result.setEvidenceNo(record.getEvidenceNo());
        result.setBizTypeDesc(record.getBizType() == null ? null : record.getBizType().getDesc());
        result.setContentHash(record.getContentHash());
        result.setCertNo(record.getCertNo());
        result.setChainTxHash(record.getChainTxHash());
        result.setEvidenceTime(record.getEvidenceTime());
        result.setBlockHeight(record.getBlockHeight());
        result.setClientId(record.getClientId());
        result.setChainName(evidenceSubmitApi.chainName(record.getClientId()));
        // 主体快照原值透传, 结构按业务类型前端自行解析 (商品类 JSON, 老数据纯名称串)
        result.setSubject(record.getSubject());
        return result;
    }

    @Override
    public Map<String, BlockEvidenceDTO> viewByBizNos(BizType bizType, Collection<String> bizNos, Integer accountType) {
        if (bizNos == null || bizNos.isEmpty()) {
            return Map.of();
        }
        String cacheKey = VIEW_CACHE_KEY + bizType.name() + ":" + accountType;
        Map<String, BlockEvidenceDTO> latest = new HashMap<>(bizNos.size());
        List<String> misses = new ArrayList<>();
        for (String bizNo : new LinkedHashSet<>(bizNos)) {
            Object cached = RedisUtil.hGet(cacheKey, bizNo);
            if (cached instanceof ChainVO vo) {
                BlockEvidenceDTO record = new BlockEvidenceDTO();
                record.setBizNo(bizNo);
                record.setClientId(vo.clientId());
                record.setBizTypeDesc(vo.bizTypeDesc());
                record.setChainTxHash(vo.chainTxHash());
                record.setEvidenceNo(vo.evidenceNo());
                record.setEvidenceState(vo.evidenceState());
                record.setEvidenceTime(vo.evidenceTime());
                record.setBlockHeight(vo.blockHeight());
                record.setChainName(vo.chainName());
                latest.put(bizNo, record);
            } else {
                misses.add(bizNo);
            }
        }
        if (!misses.isEmpty()) {
            List<BlockEvidenceDTO> records = evidenceRepository.listByBizNos(bizType, misses, accountType);
            Map<String, BlockEvidenceDTO> fetched = new HashMap<>(records.size());
            for (BlockEvidenceDTO record : records) {
                fetched.merge(record.getBizNo(), record,
                        (current, candidate) -> current.getId() >= candidate.getId() ? current : candidate);
            }
            enrichDisplay(fetched.values());
            latest.putAll(fetched);
            // 只缓存上链成功记录 (状态不可变), 存展示字段整组; 上链前不缓存保证实时读最新值
            for (Map.Entry<String, BlockEvidenceDTO> entry : fetched.entrySet()) {
                RedisUtil.hSet(cacheKey, entry.getKey(), buildChainVO(entry.getValue()));
                RedisUtil.expire(cacheKey, 5, TimeUnit.MINUTES);
            }
        }
        return latest;
    }

    /**
     * 补展示侧派生字段 (链名称取自介质客户端静态映射)
     *
     * @param records 存证记录 (同 bizNo 已按 id 最大去重)
     */
    private void enrichDisplay(Collection<BlockEvidenceDTO> records) {
        for (BlockEvidenceDTO record : records) {
            record.setChainName(evidenceSubmitApi.chainName(record.getClientId()));
        }
    }

    /**
     * 组装存证展示 VO (切面注入与缓存复用, 字段与 BlockEvidenceDTO 展示侧对齐)
     *
     * @param record 存证记录
     * @return 展示 VO
     */
    private ChainVO buildChainVO(BlockEvidenceDTO record) {
        return ChainVOBuilder.builder().clientId(record.getClientId())
                .chainTxHash(record.getChainTxHash())
                .evidenceNo(record.getEvidenceNo())
                .evidenceState(record.getEvidenceState())
                .evidenceTime(record.getEvidenceTime())
                .blockHeight(record.getBlockHeight())
                .chainName(record.getChainName())
                .bizTypeDesc(record.getBizTypeDesc())
                .build();
    }

    @Override
    public List<BlockEvidenceDTO> listByGroupNo(String bizGroupNo, Integer accountType) {
        if (StrUtil.isBlank(bizGroupNo)) {
            return List.of();
        }
        return evidenceRepository.listAllByGroupNo(bizGroupNo, accountType);
    }

    @Override
    public Long latestBlockHeight() {
        return evidenceRepository.latestBlockHeight();
    }
}
