package com.newzkl.platform.plugin.fission.model.dto;

import com.newzkl.platform.base.common.ddd.model.enums.audit.AuditEnum;
import com.newzkl.platform.plugin.fission.model.enums.BrandCoopEnum;
import lombok.Data;

import java.time.LocalDateTime;
import java.util.List;

/**
 * 品牌共建申请
 *
 * <p>泽舟共建主数据领域载体, 存 brand_coop_apply 表, 产品资料一行一条存
 * brand_coop_apply_product 表经 {@link #productList} 内存拼装</p>
 *
 * @author noah
 */
@Data
public class BrandCoopApply {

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
     * 拟共建模式 (多选)
     */
    private List<BrandCoopEnum.CoopMode> coopModes;
    /**
     * 期望通道 (多选)
     */
    private List<BrandCoopEnum.ExpectChannel> expectChannels;
    /**
     * 补充说明
     */
    private String supplement;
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
    /**
     * 产品资料列表 (详情出参, 列表查询不装配)
     */
    private List<BrandCoopApplyProduct> productList;
}
