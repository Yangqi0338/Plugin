package com.newzkl.platform.plugin.fission.model.dto;

import com.newzkl.platform.base.common.ddd.model.enums.audit.AuditEnum;
import com.newzkl.platform.plugin.fission.model.enums.ScfFinanceTypeEnum;
import lombok.Data;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;

/**
 * 供应链金融申请
 *
 * <p>供应商预申请主数据领域载体, 存 scf_finance_apply 表: 垫资代采/应收账款融资
 * 两类表单结构相同, 经 {@link #financeType} 区分; 平台人工审核, 驳回后重提落新行</p>
 *
 * @author noah
 */
@Data
public class ScfFinanceApply {

    /**
     * 申请单主键
     */
    private Long id;
    /**
     * 申请编号
     */
    private String applyNo;
    /**
     * 供应商账号ID
     */
    private Long accountId;
    /**
     * 金融产品类型
     */
    private ScfFinanceTypeEnum financeType;
    /**
     * 商家名称
     */
    private String merchantName;
    /**
     * 预申请额度 (万元)
     */
    private BigDecimal applyAmount;
    /**
     * 联系人
     */
    private String contactName;
    /**
     * 联系方式
     */
    private String contactPhone;
    /**
     * 授信号
     */
    private String creditNo;
    /**
     * 证书号
     */
    private String certificateNo;
    /**
     * 证书图片 (URL 列表)
     */
    private List<String> certificateImages;
    /**
     * 申请说明
     */
    private String applyRemark;
    /**
     * 审核状态
     */
    private AuditEnum.State auditState;
    /**
     * 审核拒绝原因
     */
    private String auditRefuseReason;
    /**
     * 提交时间
     */
    private LocalDateTime createTime;
}
