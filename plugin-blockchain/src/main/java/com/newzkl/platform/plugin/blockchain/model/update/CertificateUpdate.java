package com.newzkl.platform.plugin.blockchain.model.update;

import com.newzkl.platform.base.common.ddd.model.enums.audit.AuditEnum.State;
import com.newzkl.platform.plugin.blockchain.model.enums.CertificateState;
import lombok.Data;
import lombok.experimental.Accessors;

import java.time.LocalDateTime;

/**
 * 证书更新参数
 *
 * <p>字段非 null 才回填; 用于审核 CAS (expect→target) 与驳回后重新提交 (FAIL→AUDITING
 * 刷新快照与提交时间)</p>
 *
 * @author noah
 */
@Data
@Accessors(chain = true)
public class CertificateUpdate {

    /**
     * 证书 id (必填)
     */
    private Long id;

    /**
     * 守卫状态 (null 不守卫)
     */
    private State expect;

    /**
     * 目标状态 (必填)
     */
    private State target;

    /**
     * 处理状态守卫 (null 不守卫, 配合 expect 做证书状态 CAS)
     */
    private CertificateState certExpect;

    /**
     * 处理状态目标 (null 不回填)
     */
    private CertificateState certTarget;

    /**
     * 是否清空证书编号 (重新提交时复位, true 置 null)
     */
    private Boolean clearCertNo;

    /**
     * 驳回原因 (target=FAIL 时随审核落值)
     */
    private String auditRefuseReason;

    /**
     * 审核人账号id
     */
    private Long auditAccountId;

    /**
     * 审核时间
     */
    private LocalDateTime auditTime;

    /**
     * 提交时间 (重新提交刷新)
     */
    private LocalDateTime submitTime;

    /**
     * 门店分类名称 (重新提交刷新快照)
     */
    private String storeCategory;

    /**
     * 门店名称 (重新提交刷新快照)
     */
    private String storeName;

    /**
     * 门店地址 (重新提交刷新快照)
     */
    private String storeAddress;

    /**
     * 负责人姓名 (重新提交刷新快照)
     */
    private String contactPerson;

    /**
     * 联系方式 (重新提交刷新快照)
     */
    private String contactPhone;
}
