package com.newzkl.platform.plugin.activity.infrastructure.entity;

import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableName;
import com.newzkl.platform.base.common.core.model.money.Money;
import com.newzkl.platform.base.common.core.mybatis.entity.BaseDO;
import com.newzkl.platform.base.common.core.mybatis.handler.IEnumCommaListTypeHandler;
import com.newzkl.platform.base.common.ddd.model.enums.market.CciActivityEnum;
import lombok.Data;
import lombok.EqualsAndHashCode;
import org.dromara.autotable.annotation.ColumnDefault;
import org.dromara.autotable.annotation.ColumnType;
import org.dromara.autotable.annotation.Index;
import org.dromara.autotable.annotation.TableIndex;
import org.dromara.autotable.annotation.TableIndexes;
import org.dromara.autotable.annotation.enums.IndexTypeEnum;

import java.util.List;

/**
 * 活动订单关联 (一行一订单)
 *
 * <p>原订单表上的活动快照列 (settle_node/refund_limit_list/cci_pay_amount) 迁出至此,
 * 订单表只留 order_category + activity_id 两扩展字段; 幂等键 = orderId (唯一索引);
 * 订单落库后同事务内绑定, 插件缺席时订单按普通单处理</p>
 *
 * @author noah
 */
@EqualsAndHashCode(callSuper = true)
@Data
@TableName(autoResultMap = true)
@TableIndexes({
        @TableIndex(name = "uk_order_id", type = IndexTypeEnum.UNIQUE, fields = {"orderId", "delFlag"}),
})
public class OrderActivityDO extends BaseDO {

    /**
     * 订单ID
     */
    @Index
    private Long orderId;

    /**
     * 活动ID
     */
    @Index
    private Long activityId;

    /**
     * 活动编号
     * @ext 支付事件绑定现查活动时冗余落表 (原订单 activity_no 列迁出), 追溯用
     */
    private String activityNo;

    /**
     * 结算节点
     * @ext 分佣触发节点快照, 到达对应节点时发放分佣
     */
    private CciActivityEnum.SettleNode settleNode;

    /**
     * 售后限制项集合
     * @ext 活动售后限制勾选项快照, 逗号分隔存储 (元素 name/code 双兼容解析); 取消/售后拦截按此判断
     */
    @TableField(typeHandler = IEnumCommaListTypeHandler.class)
    private List<CciActivityEnum.RefundFlag> refundLimitList;

    /**
     * CCI 实扣金额
     * @ext 组合支付时 CCI 科目实扣部分历史快照, 默认 0 (实扣真源回归订单表 cci_pay_amount, 本表不再回补)
     */
    @ColumnDefault("0")
    @ColumnType("decimal(10,2)")
    private Money cciPayAmount;
}
