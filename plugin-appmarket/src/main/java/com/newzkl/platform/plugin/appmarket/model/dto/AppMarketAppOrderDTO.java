package com.newzkl.platform.plugin.appmarket.model.dto;

import com.newzkl.platform.base.common.core.model.money.Money;
import com.newzkl.platform.plugin.appmarket.model.enums.AppMarketEnum;
import lombok.Data;

import java.time.LocalDateTime;
import java.util.List;

/**
 * 应用订单 (订单 × 应用事实)
 *
 * @author noah
 */
@Data
public class AppMarketAppOrderDTO {

    /**
     * 主键ID
     */
    private Long id;

    /**
     * 订单主键
     */
    private Long orderId;

    /**
     * 交易单号
     */
    private String orderNo;

    /**
     * 命中的应用ID
     */
    private Long appId;

    /**
     * 应用类型快照
     */
    private AppMarketEnum.AppType appType;

    /**
     * 订单归属奖励作用域快照
     * @ext 支付匹配时确定, 含作用域类型、角色奖励、规则模板快照与权益; 历史未快照订单为空
     */
    private AppMarketRewardScopeConfig scopeSnapshot;

    /**
     * 下单会员账号 (权益受领人)
     */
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
    private Money goodsAmount;

    /**
     * 命中明细快照
     * @ext JSON 列, 每行一个 SKU 订单行
     */
    private List<AppMarketAppOrderItemDTO> itemSnapshot;

    /**
     * 命中商品 SPU 主键集合
     * @ext 与 itemSnapshot 同源, 结算商品数去重统计用
     */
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
    private List<AppMarketEnum.RefundRestriction> refundRestrictions;

    /**
     * 结算状态
     */
    private AppMarketEnum.AppOrderStatus status;

    /**
     * 支付时间
     */
    private LocalDateTime payTime;
}
