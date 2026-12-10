package com.newzkl.platform.plugin.appmarket.infrastructure.entity;

import com.baomidou.mybatisplus.annotation.TableName;
import com.newzkl.platform.base.common.core.model.money.Money;
import com.newzkl.platform.base.common.core.mybatis.entity.BaseDO;
import com.newzkl.platform.plugin.appmarket.model.dto.AppMarketAppOrderItemDTO;
import com.newzkl.platform.plugin.appmarket.model.dto.AppMarketRewardScopeConfig;
import com.newzkl.platform.plugin.appmarket.model.enums.AppMarketEnum;
import lombok.Data;
import lombok.EqualsAndHashCode;
import org.dromara.autotable.annotation.ColumnNotNull;
import org.dromara.autotable.annotation.ColumnType;
import org.dromara.autotable.annotation.Index;
import org.dromara.autotable.annotation.TableIndex;
import org.dromara.autotable.annotation.TableIndexes;
import org.dromara.autotable.annotation.enums.IndexTypeEnum;
import org.dromara.mpe.autofill.annotation.JsonSerializable;

import java.time.LocalDateTime;
import java.util.List;

/**
 * 应用订单 (订单 × 应用事实)
 *
 * <p>支付成功消费幂等以 uk_order_app 承担; 后续分佣/分红业绩统一从本表挂接</p>
 *
 * @author noah
 */
@EqualsAndHashCode(callSuper = true)
@Data
@TableName(value = "appmarket_app_order", autoResultMap = true)
@TableIndexes({
        @TableIndex(name = "uk_order_app", type = IndexTypeEnum.UNIQUE,
                fields = {"orderId", "appId", "delFlag"})
})
public class AppMarketAppOrderDO extends BaseDO {

    /**
     * 订单主键
     */
    @ColumnNotNull
    private Long orderId;

    /**
     * 交易单号
     */
    @ColumnNotNull
    @ColumnType(length = 32)
    private String orderNo;

    /**
     * 命中的应用ID
     */
    @Index
    @ColumnNotNull
    private Long appId;

    /**
     * 应用类型快照
     */
    @ColumnNotNull
    private AppMarketEnum.AppType appType;

    /**
     * 订单归属奖励作用域快照
     * @ext 支付匹配时确定, 含作用域类型、角色奖励、规则模板快照与权益; JSON 列, 历史未快照订单为空
     */
    @JsonSerializable
    private AppMarketRewardScopeConfig scopeSnapshot;

    /**
     * 下单会员账号 (权益受领人)
     */
    @ColumnNotNull
    private Long accountId;

    /**
     * 渠道商账号
     */
    private Long channelId;

    /**
     * 门店主键
     */
    private Long storeId;

    /**
     * 该应用命中订单行的货款金额合计
     * @ext 不含运费/优惠/服务费, 后续奖励基数
     */
    @ColumnNotNull
    private Money goodsAmount;

    /**
     * 命中明细快照
     * @ext JSON 列, 每行一个 SKU 订单行
     */
    @JsonSerializable
    private List<AppMarketAppOrderItemDTO> itemSnapshot;

    /**
     * 命中商品 SPU 主键集合
     * @ext 与 itemSnapshot 同源, 结算商品数去重统计用
     */
    @JsonSerializable
    private List<Long> spuIds;

    /**
     * 订单来源应用类型
     * @ext 活动类来源行必填, 模板行为空
     */
    private AppMarketEnum.AppType sourceAppType;

    /**
     * 订单来源应用ID
     * @ext 活动类来源行必填, 模板行为空
     */
    private Long sourceAppId;

    /**
     * 分佣结算节点快照
     */
    private AppMarketEnum.SettlementTime settlementTime;

    /**
     * 退款限制快照
     * @ext 支付成功时应用配置的售后限制编码列表, 空表示不额外限制; JSON 列
     */
    @JsonSerializable
    private List<AppMarketEnum.RefundRestriction> refundRestrictions;

    /**
     * 结算状态
     */
    @ColumnNotNull
    private AppMarketEnum.AppOrderStatus status;

    /**
     * 支付时间
     */
    @Index
    @ColumnNotNull
    private LocalDateTime payTime;
}
