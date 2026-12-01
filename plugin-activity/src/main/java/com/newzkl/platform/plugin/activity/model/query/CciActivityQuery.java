package com.newzkl.platform.plugin.activity.model.query;

import com.newzkl.platform.base.common.ddd.model.enums.market.CciActivityEnum;
import com.newzkl.platform.base.common.ddd.model.query.PageQuery;
import lombok.Data;
import lombok.EqualsAndHashCode;

import java.time.LocalDateTime;

/**
 * CCI 分销活动查询
 */
@Data
@EqualsAndHashCode(callSuper = true)
public class CciActivityQuery extends PageQuery {

    /**
     * 活动ID
     * @ext 精确匹配
     */
    private Long id;

    /**
     * 活动编号
     * @ext 精确匹配
     */
    private String activityNo;

    /**
     * 活动名称
     * @ext 模糊匹配
     */
    private String name;

    /**
     * 活动状态
     */
    private CciActivityEnum.State state;

    /**
     * 活动类型
     */
    private CciActivityEnum.Type type;

    /**
     * 结算节点
     */
    private CciActivityEnum.SettleNode settleNode;

    /**
     * 开始时间下限 (含)
     */
    private LocalDateTime startTimeBegin;

    /**
     * 开始时间上限 (含)
     */
    private LocalDateTime startTimeEnd;
}
