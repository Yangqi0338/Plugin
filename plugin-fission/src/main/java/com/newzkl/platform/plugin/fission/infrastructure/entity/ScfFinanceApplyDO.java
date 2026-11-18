package com.newzkl.platform.plugin.fission.infrastructure.entity;

import com.baomidou.mybatisplus.annotation.TableName;
import com.newzkl.platform.base.common.core.mybatis.entity.BaseDO;
import com.newzkl.platform.base.common.core.utils.generator.BusinessCode;
import com.newzkl.platform.base.common.core.utils.generator.BusinessType;
import com.newzkl.platform.base.common.ddd.model.enums.audit.AuditEnum;
import com.newzkl.platform.plugin.fission.model.enums.ScfFinanceTypeEnum;
import lombok.Data;
import lombok.EqualsAndHashCode;
import org.dromara.autotable.annotation.Index;
import org.dromara.mpe.autofill.annotation.JsonSerializable;

import java.math.BigDecimal;
import java.util.List;

/**
 * 供应链金融申请
 *
 * <p>供应链金融预申请主数据: 供应商提交垫资代采/应收账款融资表单, 平台人工审核,
 * 审核态直接落本表; 申请归属 fission 域, 故实体落 plugin-fission</p>
 *
 * @author noah
 */
@EqualsAndHashCode(callSuper = true)
@Data
@TableName(autoResultMap = true)
public class ScfFinanceApplyDO extends BaseDO {

    /**
     * 申请编号
     * @ext insert 时空值由发号器按 SCF_FINANCE_APPLY 类型自动生成 (SCF 前缀)
     */
    @BusinessCode(BusinessType.SCF_FINANCE_APPLY)
    private String applyNo;
    /**
     * 供应商账号ID (查询)
     */
    @Index
    private Long accountId;
    /**
     * 金融产品类型 (查询)
     */
    @Index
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
     * 证书图片 (URL 列表, JSON 列)
     */
    @JsonSerializable
    private List<String> certificateImages;
    /**
     * 申请说明
     */
    private String applyRemark;
    /**
     * 审核状态 (查询)
     */
    private AuditEnum.State auditState;
    /**
     * 审核拒绝原因
     */
    private String auditRefuseReason;
}
