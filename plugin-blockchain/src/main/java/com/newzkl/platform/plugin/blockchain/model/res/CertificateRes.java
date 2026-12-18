package com.newzkl.platform.plugin.blockchain.model.res;

import com.newzkl.platform.plugin.blockchain.model.enums.CertificateDisplayState;
import com.newzkl.platform.plugin.blockchain.model.enums.CertificateState;
import com.newzkl.platform.plugin.blockchain.model.enums.CertificateType;
import lombok.Data;

import java.io.Serializable;
import java.time.LocalDateTime;

/**
 * 我的证书出参 (C 端办理进度页)
 *
 * <p>展示状态由后端算好 (displayState), 前端零推导; 待申请/待解锁为无证书记录派生态,
 * 此时证书处理状态与编号等字段无值</p>
 *
 * @author noah
 */
@Data
public class CertificateRes implements Serializable {

    /**
     * 证书类型
     */
    private CertificateType certType;

    /**
     * 展示状态 (待申请/待解锁/申请中/已持有/未通过, 后端按落库状态与依赖关系派生)
     */
    private CertificateDisplayState displayState;

    /**
     * 证书处理状态 (落库三态, 无证书记录为 null)
     */
    private CertificateState certState;

    /**
     * 证书编号 (存证编号, 上链成功后回写, 仅已持有有值)
     */
    private String certNo;

    /**
     * 关联门店名称 (提交时点快照)
     */
    private String storeName;

    /**
     * 提交时间
     */
    private LocalDateTime submitTime;

    /**
     * 签发日期 (审核通过时间, 仅已持有有值)
     */
    private LocalDateTime auditTime;

    /**
     * 存证编号 (证书已持有后有值, 核验入口)
     */
    private String evidenceNo;
}
