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
 * CCI 活动订单关联 (一行一订单)
 *
 * <p>原订单表上的活动快照列 (settle_node/refund_limit_list) 迁出至此, 并承接 CCI 订单的
 * 下单人与支付快照 (组合支付总额/余额/CCI 实付) 及分佣总额记录; 订单表只留 order_category + activity_id
 * 两扩展字段; 幂等键 = orderId (唯一索引); 支付成功事件绑定, 插件缺席时订单按普通单处理</p>
 *
 * @author noah
 */
@EqualsAndHashCode(callSuper = true)
@Data
@TableName(autoResultMap = true)
@TableIndexes({
        @TableIndex(name = "uk_order_id", type = IndexTypeEnum.UNIQUE, fields = {"orderId", "delFlag"}),
})
public class CciActivityOrderRelationDO extends BaseDO {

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
     * 订单号
     * @ext 支付事件绑定时冗余落表, 月账单订单明细展示用 (订单号真源在订单表)
     */
    private String orderNo;

    /**
     * 下单人账号ID
     * @ext 报单人, 分佣追代起点 (generation 0 受益人)
     */
    private Long reporterAccountId;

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
     * 组合支付总金额
     * @ext 订单应付总额快照 (三方 + CCI + 余额实付), 支付事件绑定时落表, 默认 0
     */
    @ColumnDefault("0")
    @ColumnType("decimal(10,2)")
    private Money payAmount;

    /**
     * 余额支付金额
     * @ext 组合支付时余额科目实付快照, 默认 0
     */
    @ColumnDefault("0")
    @ColumnType("decimal(10,2)")
    private Money balancePayAmount;

    /**
     * CCI 支付金额
     * @ext 组合支付时 CCI 科目实付快照, 默认 0 (实扣真源在订单表 cci_pay_amount, 本表为追溯快照)
     */
    @ColumnDefault("0")
    @ColumnType("decimal(10,2)")
    private Money cciPayAmount;

    /**
     * 订单商品金额
     * @ext 月度账单项目月营收口径 (订单 goods_amount), 支付事件绑定时落表, 默认 0
     */
    @ColumnDefault("0")
    @ColumnType("decimal(10,2)")
    private Money goodsAmount;

    /**
     * 商品 SPU 编号
     * @ext 月度账单结算商品数去重口径, 支付事件绑定时落表
     */
    private Long spuId;

    /**
     * 分佣余额总额
     * @ext 分佣发放后回填, 默认 0
     */
    @ColumnDefault("0")
    @ColumnType("decimal(10,2)")
    private Money commissionBalanceTotal;

    /**
     * 分佣 CCI 总个数
     * @ext 分佣发放后回填, 默认 0
     */
    @ColumnDefault("0")
    @ColumnType("decimal(10,2)")
    private Money commissionCciTotal;
}
