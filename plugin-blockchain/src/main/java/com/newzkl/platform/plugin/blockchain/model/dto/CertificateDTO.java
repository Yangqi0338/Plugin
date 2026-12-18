package com.newzkl.platform.plugin.blockchain.model.dto;

import com.newzkl.platform.base.common.ddd.model.enums.audit.AuditEnum.State;
import com.newzkl.platform.base.common.ddd.model.enums.blockchain.BlockchainEnum;
import com.newzkl.platform.plugin.blockchain.model.enums.CertificateState;
import com.newzkl.platform.plugin.blockchain.model.enums.CertificateType;
import lombok.Data;

import java.io.Serializable;
import java.time.LocalDateTime;

/**
 * 证书 DTO
 *
 * @author noah
 */
@Data
public class CertificateDTO implements Serializable {

    /**
     * 证书 id
     */
    private Long id;

    /**
     * 证书编号 (存证编号, 上链成功后回写; 提交时为空)
     */
    private String certNo;

    /**
     * 证书处理状态
     */
    private CertificateState certState;

    /**
     * 持有人账号id (渠道商)
     */
    private Long accountId;

    /**
     * 持有人账号类型 (链账户口径)
     */
    private Integer accountType;

    /**
     * 证书类型
     */
    private CertificateType certType;

    /**
     * 门店分类名称 (提交时点快照)
     */
    private String storeCategory;

    /**
     * 门店名称 (提交时点快照)
     */
    private String storeName;

    /**
     * 门店地址 (提交时点快照)
     */
    private String storeAddress;

    /**
     * 负责人姓名 (提交时点快照)
     */
    private String contactPerson;

    /**
     * 联系方式 (提交时点快照)
     */
    private String contactPhone;

    /**
     * 审核状态
     */
    private State auditState;

    /**
     * 驳回原因
     */
    private String auditRefuseReason;

    /**
     * 提交时间
     */
    private LocalDateTime submitTime;

    /**
     * 审核时间
     */
    private LocalDateTime auditTime;

    /**
     * 审核人账号id
     */
    private Long auditAccountId;

    /**
     * 存证状态
     *
     * @ext 反查自证书签发存证记录, 仅审核通过的证书有值; 上链中/待上链等中间态以列表查询时点为准
     */
    private BlockchainEnum.State evidenceState;

    /**
     * 存证编号
     *
     * @ext 反查自证书签发存证记录, 核验页凭此编号发起核验
     */
    private String evidenceNo;

    /**
     * 链上证书编号
     *
     * @ext 反查自证书签发存证记录 (上链时以内容摘要 hash 落 cert_no), 与业务证书编号无碍, 仅上链成功后有值
     */
    private String chainCertNo;

    /**
     * 链上交易hash
     *
     * @ext 反查自证书签发存证记录, 仅上链成功后有值; 伪存证介质同样生成仿真 hash
     */
    private String chainTxHash;
}
