package com.newzkl.platform.plugin.activity.model.dto;

import com.newzkl.platform.base.common.ddd.model.dto.BaseDTO;
import com.newzkl.platform.base.common.ddd.model.enums.market.CciActivityEnum;
import lombok.Data;
import lombok.EqualsAndHashCode;

import java.time.LocalDateTime;
import java.util.List;

/**
 * CCI 分销活动领域对象
 */
@Data
@EqualsAndHashCode(callSuper = true)
public class CciActivityDTO extends BaseDTO {

    /**
     * 活动编号
     * @ext @BusinessCode 自动取号, 前缀 CCA
     */
    private String activityNo;

    /**
     * 活动名称
     */
    private String name;

    /**
     * 活动简介
     * @ext 120 字内
     */
    private String intro;

    /**
     * 活动开始时间
     */
    private LocalDateTime startTime;

    /**
     * 活动结束时间
     */
    private LocalDateTime endTime;

    /**
     * 结算节点
     * @ext 分佣触发节点, 四值均可配
     */
    private CciActivityEnum.SettleNode settleNode;

    /**
     * 售后限制标记
     * @ext JSON 列, 下单时快照转限制项 code list 进订单 refundLimitList
     */
    private CciRefundFlags refundFlags;

    /**
     * 等级名称列表
     * @ext 活动级覆盖字典默认值, 下标即代际 0-4
     */
    private List<String> levelNames;

    /**
     * 奖项名称列表
     * @ext 活动级覆盖字典默认值, 下标即代际 0-4
     */
    private List<String> awardNames;

    /**
     * 奖励配置列表
     * @ext JSON 列持久化于主表 awards, 一代际一项
     */
    private List<CciActivityAwardDTO> awards;

    /**
     * 活动状态
     */
    private CciActivityEnum.State state;

    /**
     * 活动类型
     * @ext 历史活动为 DISTRIBUTION
     */
    private CciActivityEnum.Type type;

    /**
     * 合伙人活动配置
     * @ext JSON 列, 仅 type=PARTNER 时存在
     */
    private CciPartnerActivityConfigDTO partnerConfig;

    /**
     * 线上门店活动配置
     * @ext JSON 列, 仅 type=ONLINE_STORE 时存在
     */
    private CciOnlineStoreActivityConfigDTO onlineStoreConfig;

    /**
     * 活动有效商品数
     * @ext 列表页填充, 非持久化字段
     */
    private Long goodsCount;
}
