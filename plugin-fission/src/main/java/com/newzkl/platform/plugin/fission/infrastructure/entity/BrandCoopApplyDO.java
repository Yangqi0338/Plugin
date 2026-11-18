package com.newzkl.platform.plugin.fission.infrastructure.entity;

import com.baomidou.mybatisplus.annotation.TableName;
import com.newzkl.platform.base.common.core.mybatis.entity.BaseDO;
import com.newzkl.platform.base.common.core.utils.generator.BusinessCode;
import com.newzkl.platform.base.common.core.utils.generator.BusinessType;
import com.newzkl.platform.base.common.ddd.model.enums.audit.AuditEnum;
import com.newzkl.platform.plugin.fission.model.enums.BrandCoopEnum;
import lombok.Data;
import lombok.EqualsAndHashCode;
import org.dromara.autotable.annotation.Index;
import org.dromara.mpe.autofill.annotation.JsonSerializable;

import java.util.List;

/**
 * 品牌共建申请
 *
 * <p>泽舟共建表单主数据: 供应商四步表单提交, 平台人工审核, 审核态直接落本表。
 * 申请归属 fission 域, 故实体落 plugin-fission</p>
 *
 * @author noah
 */
@EqualsAndHashCode(callSuper = true)
@Data
@TableName(autoResultMap = true)
public class BrandCoopApplyDO extends BaseDO {

    /**
     * 申请编号
     * @ext insert 时空值由发号器按 BRAND_COOP_APPLY 类型自动生成 (GC 前缀)
     */
    @BusinessCode(BusinessType.BRAND_COOP_APPLY)
    private String applyNo;
    /**
     * 供应商账号ID (查询)
     */
    @Index
    private Long accountId;
    /**
     * 商家名称
     */
    private String merchantName;
    /**
     * 联系人
     */
    private String contact;
    /**
     * 联系方式
     */
    private String contactPhone;
    /**
     * 拟共建品牌
     */
    private String brandName;
    /**
     * 品牌类目
     */
    private String brandCategory;
    /**
     * 拟共建路径
     */
    private BrandCoopEnum.BuildPath buildPath;
    /**
     * 产品概述
     */
    private String productOverview;
    /**
     * 拟共建模式 (多选, JSON 列)
     */
    @JsonSerializable
    private List<BrandCoopEnum.CoopMode> coopModes;
    /**
     * 期望通道 (多选, JSON 列)
     */
    @JsonSerializable
    private List<BrandCoopEnum.ExpectChannel> expectChannels;
    /**
     * 补充说明
     */
    private String supplement;
    /**
     * 审核状态 (查询)
     */
    private AuditEnum.State auditState;
    /**
     * 审核拒绝原因
     */
    private String auditRefuseReason;
}
