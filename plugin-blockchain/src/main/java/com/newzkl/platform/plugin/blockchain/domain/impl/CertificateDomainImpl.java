package com.newzkl.platform.plugin.blockchain.domain.impl;

import com.baomidou.mybatisplus.core.metadata.IPage;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.newzkl.platform.base.biz.store.application.service.StoreService;
import com.newzkl.platform.base.biz.store.model.dto.StoreExtInfo;
import com.newzkl.platform.base.biz.store.model.res.StoreRes;
import com.newzkl.platform.base.common.core.mq.infrastructure.utils.MQUtil;
import com.newzkl.platform.base.common.core.mq.model.constant.MQ;
import com.newzkl.platform.base.common.core.model.exception.BaseErrorCode;
import com.newzkl.platform.base.common.core.model.exception.BusinessException;
import com.newzkl.platform.base.common.ddd.model.auth.SecurityUtils;
import com.newzkl.platform.base.common.ddd.model.enums.account.AccountEnum;
import com.newzkl.platform.base.common.ddd.model.enums.audit.AuditEnum.State;
import com.newzkl.platform.base.common.ddd.model.enums.blockchain.BlockchainEnum.BizType;
import com.newzkl.platform.base.common.ddd.model.enums.finance.PurseEnum;
import com.newzkl.platform.plugin.blockchain.domain.CertificateDomain;
import com.newzkl.platform.plugin.blockchain.domain.adapt.repository.CertificateRepository;
import com.newzkl.platform.plugin.blockchain.domain.adapt.repository.EvidenceRepository;
import com.newzkl.platform.plugin.blockchain.model.dto.BlockEvidenceDTO;
import com.newzkl.platform.plugin.blockchain.model.dto.CertificateDTO;
import com.newzkl.platform.plugin.blockchain.model.enums.CertificateDisplayState;
import com.newzkl.platform.plugin.blockchain.model.enums.CertificateState;
import com.newzkl.platform.plugin.blockchain.model.enums.CertificateType;
import com.newzkl.platform.plugin.blockchain.model.event.CertificateIssuedEvent;
import com.newzkl.platform.plugin.blockchain.model.query.CertificateQuery;
import com.newzkl.platform.plugin.blockchain.model.res.CertificateRes;
import com.newzkl.platform.plugin.blockchain.model.res.CertificateStatusRes;
import com.newzkl.platform.plugin.blockchain.model.update.CertificateUpdate;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.Arrays;
import java.util.List;
import java.util.Map;
import java.util.function.Function;
import java.util.stream.Collectors;

/**
 * 证书领域实现
 *
 * <p>证书与存证同账号同类型唯一 (驳回重新办理复用); 审核通过同事务投递
 * certificate:issued 事件, 发送侧钩子按 BizType=CERTIFICATE_ISSUE 落证书类型存证</p>
 *
 * @author noah
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class CertificateDomainImpl implements CertificateDomain {

    private final CertificateRepository certificateRepository;

    private final EvidenceRepository evidenceRepository;

    private final StoreService storeService;

    @Override
    public void submit(CertificateType certType) {
        Long accountId = SecurityUtils.getAccountId();
        if (accountId == null || !SecurityUtils.getIdentityList().contains(AccountEnum.Identity.CHANNEL)) {
            throw new BusinessException(BaseErrorCode.PARAM, "仅渠道商可办理数字权益证书");
        }
        // 门店开通信息 = 上链信息快照来源, 两个证书类型前置均要求已开通数字门店
        StoreRes store = requireStore(accountId);
        requirePriorCert(accountId, certType);

        CertificateDTO existing = certificateRepository.findByAccount(accountId, certType);
        LocalDateTime now = LocalDateTime.now();
        if (existing != null) {
            CertificateState current = resolveState(existing);
            if (current == CertificateState.APPLYING) {
                throw new BusinessException(BaseErrorCode.PARAM, "证书办理中, 请勿重复办理");
            }
            if (current == CertificateState.OWNED) {
                throw new BusinessException(BaseErrorCode.PARAM, "证书已签发, 无需重复办理");
            }
            // 未通过: 重新办理复用同证书, 刷新快照与提交时间, 复位申请中并清空证书编号
            boolean updated = certificateRepository.updateAudit(new CertificateUpdate()
                    .setId(existing.getId())
                    .setExpect(State.FAIL)
                    .setTarget(State.AUDITING)
                    .setCertTarget(CertificateState.APPLYING)
                    .setClearCertNo(true)
                    .setSubmitTime(now)
                    .setStoreCategory(categoryName(store))
                    .setStoreName(store.getName())
                    .setStoreAddress(store.getAddress())
                    .setContactPerson(contactName(store))
                    .setContactPhone(contactPhone(store)));
            if (!updated) {
                throw new BusinessException(BaseErrorCode.PARAM, "证书状态已变更, 请刷新后重试");
            }
            return;
        }

        CertificateDTO record = new CertificateDTO();
        record.setAccountId(accountId);
        record.setAccountType(PurseEnum.User.CHANNEL.getCode());
        record.setCertType(certType);
        record.setStoreCategory(categoryName(store));
        record.setStoreName(store.getName());
        record.setStoreAddress(store.getAddress());
        record.setContactPerson(contactName(store));
        record.setContactPhone(contactPhone(store));
        record.setAuditState(State.AUDITING);
        record.setCertState(CertificateState.APPLYING);
        record.setSubmitTime(now);
        certificateRepository.create(record);
    }

    @Override
    public CertificateStatusRes status() {
        Long accountId = SecurityUtils.getAccountId();
        CertificateStatusRes res = new CertificateStatusRes();
        if (accountId == null) {
            return res;
        }
        res.setStoreOpened(storeService.storeByChannel(accountId) != null);
        res.setStoreOwnershipCert(ownedOf(accountId, CertificateType.STORE_OWNERSHIP));
        res.setDataResourceCert(ownedOf(accountId, CertificateType.DATA_RESOURCE_OWNERSHIP));
        return res;
    }

    /**
     * 登录渠道商是否已持有某类型证书 (已签发 OWNED 口径, 申请中/驳回均不算)
     *
     * @param accountId 渠道商账号 id
     * @param certType  证书类型
     * @return 已持有返回 true
     */
    private boolean ownedOf(Long accountId, CertificateType certType) {
        CertificateDTO record = certificateRepository.findByAccount(accountId, certType);
        return record != null && resolveState(record) == CertificateState.OWNED;
    }

    @Override
    public List<CertificateRes> myList() {
        Long accountId = SecurityUtils.getAccountId();
        return Arrays.stream(CertificateType.values())
                .map(certType -> myApplyOf(accountId, certType))
                .toList();
    }

    /**
     * 我的证书办理进度组装 (单类型口径, myList 共用)
     *
     * <p>展示状态后端派生 (displayState): 有记录按证书处理状态映射, 无记录按依赖关系派生
     * 待申请/待解锁; 存证编号以存证记录为单一来源, 仅已持有后反查</p>
     *
     * @param accountId 渠道商账号 id
     * @param certType  证书类型
     * @return 列表出参, 每种证书类型固定一条
     */
    private CertificateRes myApplyOf(Long accountId, CertificateType certType) {
        CertificateRes res = new CertificateRes();
        res.setCertType(certType);
        CertificateDTO record = certificateRepository.findByAccount(accountId, certType);
        if (record == null) {
            res.setDisplayState(defaultDisplayState(accountId, certType));
            return res;
        }
        CertificateState current = resolveState(record);
        res.setDisplayState(toDisplayState(current));
        res.setCertState(current);
        res.setCertNo(record.getCertNo());
        res.setStoreName(record.getStoreName());
        res.setSubmitTime(record.getSubmitTime());
        res.setAuditTime(record.getAuditTime());
        if (current == CertificateState.OWNED) {
            // 存证编号以存证记录为单一来源 (签发即落存证)
            BlockEvidenceDTO evidence = evidenceRepository.find(null, BizType.CERTIFICATE_ISSUE,
                    String.valueOf(record.getId()), PurseEnum.User.CHANNEL.getCode());
            if (evidence != null) {
                res.setEvidenceNo(evidence.getEvidenceNo());
            }
        }
        return res;
    }

    /**
     * 证书处理状态归位 (cert_state 兼容存量: 列上线前的记录按审核态归位, 申请窗口并入申请中)
     */
    private CertificateState resolveState(CertificateDTO record) {
        if (record.getCertState() != null) {
            return record.getCertState();
        }
        return switch (record.getAuditState()) {
            case SUCCESS, AUDITING, CUSTOM -> CertificateState.APPLYING;
            case FAIL, STOP -> CertificateState.REFUSED;
        };
    }

    /**
     * 落库状态映射展示状态
     */
    private CertificateDisplayState toDisplayState(CertificateState state) {
        return switch (state) {
            case APPLYING -> CertificateDisplayState.APPLYING;
            case OWNED -> CertificateDisplayState.OWNED;
            case REFUSED -> CertificateDisplayState.REFUSED;
        };
    }

    /**
     * 无证书记录的展示状态派生 (依赖关系: 数据资源持有权需门店持有权证书已持有, 否则待解锁)
     */
    private CertificateDisplayState defaultDisplayState(Long accountId, CertificateType certType) {
        if (certType != CertificateType.DATA_RESOURCE_OWNERSHIP) {
            return CertificateDisplayState.WAIT_APPLY;
        }
        CertificateDTO prior = certificateRepository.findByAccount(accountId, CertificateType.STORE_OWNERSHIP);
        if (prior != null && resolveState(prior) == CertificateState.OWNED) {
            return CertificateDisplayState.WAIT_APPLY;
        }
        return CertificateDisplayState.WAIT_UNLOCK;
    }

    @Override
    public IPage<CertificateDTO> page(CertificateQuery query) {
        CertificateQuery fixed = new CertificateQuery();
        fixed.setPageNo(query.getPageNo());
        fixed.setPageSize(query.getPageSize());
        fixed.setCertType(query.getCertType());
        fixed.setAuditState(query.getAuditState());
        fixed.setStoreName(query.getStoreName());
        // 非平台侧按登录人圈定 (无登录态返回空页)
        if (!isPlatform()) {
            Long accountId = SecurityUtils.getAccountId();
            if (accountId == null) {
                return new Page<>(query.getPageNo(), query.getPageSize(), 0);
            }
            fixed.setAccountId(accountId);
        }
        IPage<CertificateDTO> page = certificateRepository.pageByQuery(fixed);
        fillEvidence(page.getRecords());
        return page;
    }

    /**
     * 批量回填存证结果 (审核通过即签发, 反查证书类型存证记录全状态)
     *
     * <p>存证编号/链上证书编号/交易 hash 以存证记录为单一来源 (同 myApply 口径);
     * 存证中间态 (待上链/上链中/失败) 以查询时点为准, 未签发的证书不反查</p>
     *
     * @param records 当前页证书, 允许空
     */
    private void fillEvidence(List<CertificateDTO> records) {
        if (records == null || records.isEmpty()) {
            return;
        }
        List<String> issuedBizNos = records.stream()
                .filter(record -> record.getAuditState() == State.SUCCESS)
                .map(record -> String.valueOf(record.getId()))
                .toList();
        if (issuedBizNos.isEmpty()) {
            return;
        }
        Map<String, BlockEvidenceDTO> evidenceMap = evidenceRepository.listAllByBizNos(
                        BizType.CERTIFICATE_ISSUE, issuedBizNos, PurseEnum.User.CHANNEL.getCode()).stream()
                .collect(Collectors.toMap(BlockEvidenceDTO::getBizNo, Function.identity(), (first, second) -> first));
        for (CertificateDTO record : records) {
            BlockEvidenceDTO evidence = evidenceMap.get(String.valueOf(record.getId()));
            if (evidence == null) {
                continue;
            }
            record.setEvidenceState(evidence.getEvidenceState());
            record.setEvidenceNo(evidence.getEvidenceNo());
            record.setChainCertNo(evidence.getCertNo());
            record.setChainTxHash(evidence.getChainTxHash());
        }
    }

    @Override
    @Transactional
    public void pass(Long id) {
        CertificateDTO record = certificateRepository.find(id);
        if (record == null) {
            throw new BusinessException(BaseErrorCode.PARAM, "证书不存在");
        }
        LocalDateTime now = LocalDateTime.now();
        boolean updated = certificateRepository.updateAudit(new CertificateUpdate()
                .setId(id)
                .setExpect(State.AUDITING)
                .setTarget(State.SUCCESS)
                .setAuditAccountId(SecurityUtils.getAccountId())
                .setAuditTime(now));
        if (!updated) {
            throw new BusinessException(BaseErrorCode.PARAM, "证书状态已变更, 请刷新后重试");
        }
        MQUtil.send(MQ.Tag.CERTIFICATE_ISSUED, new CertificateIssuedEvent(id, record.getCertType(), now));
        log.info("证书签发事件已投递, tag : {}, certId : {}, certType : {}",
                MQ.Tag.CERTIFICATE_ISSUED, id, record.getCertType());
    }

    @Override
    public void refuse(Long id, String reason) {
        boolean updated = certificateRepository.updateAudit(new CertificateUpdate()
                .setId(id)
                .setExpect(State.AUDITING)
                .setTarget(State.FAIL)
                .setCertTarget(CertificateState.REFUSED)
                .setAuditRefuseReason(reason)
                .setAuditAccountId(SecurityUtils.getAccountId())
                .setAuditTime(LocalDateTime.now()));
        if (!updated) {
            throw new BusinessException(BaseErrorCode.PARAM, "证书状态已变更, 请刷新后重试");
        }
    }

    /**
     * 前置校验: 已开通数字门店 (门店开通信息 = 上链信息快照来源)
     */
    private StoreRes requireStore(Long accountId) {
        StoreRes store = storeService.storeByChannel(accountId);
        if (store == null) {
            throw new BusinessException(BaseErrorCode.PARAM, "请先开通数字门店");
        }
        return store;
    }

    /**
     * 前置校验: 数据资源持有权需数字门店持有权证书已持有 (上链成功, 三步依赖, 见 UI 稿)
     */
    private void requirePriorCert(Long accountId, CertificateType certType) {
        if (certType != CertificateType.DATA_RESOURCE_OWNERSHIP) {
            return;
        }
        CertificateDTO prior = certificateRepository.findByAccount(accountId, CertificateType.STORE_OWNERSHIP);
        if (prior == null || resolveState(prior) != CertificateState.OWNED) {
            throw new BusinessException(BaseErrorCode.PARAM, "请先获取数字门店持有权");
        }
    }

    /**
     * 当前登录人是否平台侧 (identity 为 null 按非平台处理)
     */
    private boolean isPlatform() {
        AccountEnum.Identity identity = SecurityUtils.getIdentity();
        return identity == AccountEnum.Identity.PLATFORM || identity == AccountEnum.Identity.EMP;
    }

    /**
     * 门店分类名称快照 (extInfo 缺失落 null, 空字段不造值)
     */
    private String categoryName(StoreRes store) {
        return store.getTypeName();
    }

    /**
     * 负责人姓名快照
     */
    private String contactName(StoreRes store) {
        StoreExtInfo ext = store.getExtInfo();
        return ext == null ? null : ext.getContactName();
    }

    /**
     * 联系方式快照
     */
    private String contactPhone(StoreRes store) {
        StoreExtInfo ext = store.getExtInfo();
        return ext == null ? null : ext.getContactPhone();
    }
}
