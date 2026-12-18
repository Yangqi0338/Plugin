package com.newzkl.platform.plugin.bi.model.enums;

import lombok.AllArgsConstructor;
import lombok.Getter;

import java.util.Arrays;
import java.util.List;

/**
 * 门店展示指标枚举
 *
 * <p>门店数据累加配置页可勾选的 26 项指标, 字段映射权威见同包 Res; target 决定指标叠加进哪个 Res
 * (DATAFLOW={@link com.newzkl.platform.plugin.bi.model.res.store.StoreDataflowRes},
 * ONCHAIN={@link com.newzkl.platform.plugin.bi.model.res.store.StoreOnchainSummaryRes},
 * OVERVIEW={@link com.newzkl.platform.plugin.bi.model.res.store.StoreHomeOverviewRes} 的 current,
 * DATASET={@link com.newzkl.platform.plugin.bi.model.res.channel.DatasetSummaryRes} 按 datasetType 取 total);
 * 交易节点/可信存证两项同值叠加进数据流与上链两块, 以 target=ONCHAIN + applyToDataflowToo 表达双落点;
 * 常量顺序即配置页展示顺序</p>
 *
 * @author noah
 */
@Getter
@AllArgsConstructor
public enum StoreDisplayTypeEnum {

    /** 页面曝光 PV */
    PAGE_EXPOSE("页面曝光 PV", StoreDisplayTarget.DATAFLOW, false),
    /** 页面浏览 PV */
    PAGE_VIEW("页面浏览 PV", StoreDisplayTarget.DATAFLOW, false),
    /** 访客进入 UV */
    VISITOR_UV("访客进入 UV", StoreDisplayTarget.DATAFLOW, false),
    /** 商品访问次数 */
    GOODS_VISIT("商品访问次数", StoreDisplayTarget.DATAFLOW, false),
    /** 商品收藏次数 */
    GOODS_COLLECT("商品收藏次数", StoreDisplayTarget.DATAFLOW, false),
    /** 商品加购次数 */
    ADD_CART("商品加购次数", StoreDisplayTarget.DATAFLOW, false),
    /** 下单支付 */
    ORDER_PAY("下单支付", StoreDisplayTarget.DATAFLOW, false),
    /** 履约配送 */
    FULFILL_DELIVER("履约配送", StoreDisplayTarget.DATAFLOW, false),
    /** 签收 */
    LOGISTICS_SIGNED("签收", StoreDisplayTarget.DATAFLOW, false),
    /** 结算 */
    SETTLE("结算", StoreDisplayTarget.DATAFLOW, false),
    /** 交易节点上报 */
    TRADE_NODES("交易节点上报", StoreDisplayTarget.ONCHAIN, true),
    /** 可信存证 */
    TRUSTED_EVIDENCE("可信存证", StoreDisplayTarget.ONCHAIN, true),
    /** 支付买家数 */
    BUYER_COUNT("支付买家数", StoreDisplayTarget.OVERVIEW, false),
    /** 新买家数 */
    NEW_BUYER_COUNT("新买家数", StoreDisplayTarget.OVERVIEW, false),
    /** 支付订单数 */
    PAY_ORDER_COUNT("支付订单数", StoreDisplayTarget.OVERVIEW, false),
    /** 支付金额 */
    PAY_AMOUNT("支付金额", StoreDisplayTarget.OVERVIEW, false),
    /** 退款金额 */
    REFUND_AMOUNT("退款金额", StoreDisplayTarget.OVERVIEW, false),
    /** 退款订单数 */
    REFUND_ORDER_COUNT("退款订单数", StoreDisplayTarget.OVERVIEW, false),
    /** 客单价 */
    AVG_ORDER_AMOUNT("客单价", StoreDisplayTarget.OVERVIEW, false),
    /** 复购率 */
    REPURCHASE_RATE("复购率", StoreDisplayTarget.OVERVIEW, false),
    /** 会员数据集 */
    DATASET_MEMBER("会员数据集", StoreDisplayTarget.DATASET, false),
    /** 商品数据集 */
    DATASET_GOODS("商品数据集", StoreDisplayTarget.DATASET, false),
    /** 订单数据集 */
    DATASET_ORDER("订单数据集", StoreDisplayTarget.DATASET, false),
    /** 履约数据集 */
    DATASET_FULFILLMENT("履约数据集", StoreDisplayTarget.DATASET, false),
    /** 消费数据集 */
    DATASET_CONSUMPTION("消费数据集", StoreDisplayTarget.DATASET, false),
    /** 行为数据集 */
    DATASET_BEHAVIOR("行为数据集", StoreDisplayTarget.DATASET, false),
    ;

    /**
     * 指标编码 (即枚举 name, 落库存储码)
     *
     * @return 指标编码
     */
    public String getCode() {
        return name();
    }

    /** 配置页展示名 */
    private final String desc;
    /** 指标归属块 (决定叠加进哪个 Res) */
    private final StoreDisplayTarget target;
    /** 是否同时叠加进数据流卡片 (仅 ONCHAIN 双落点项为 true) */
    private final boolean applyToDataflowToo;

    /**
     * 按归属块取指标列表 (配置页展示顺序)
     *
     * <p>DATAFLOW 块含 applyToDataflowToo=true 的上链双落点项; 其余块只含本块指标</p>
     *
     * @param target 归属块
     * @return 指标列表 (声明序, 非 null)
     */
    public static List<StoreDisplayTypeEnum> listByTarget(StoreDisplayTarget target) {
        return Arrays.stream(values())
                .filter(item -> item.target == target
                        || (target == StoreDisplayTarget.DATAFLOW && item.applyToDataflowToo))
                .toList();
    }

    /**
     * 按编码反查指标
     *
     * @param code 指标编码 (枚举 name)
     * @return 匹配的指标
     * @throws IllegalArgumentException 编码为 null 或无匹配项
     */
    public static StoreDisplayTypeEnum ofCode(String code) {
        for (StoreDisplayTypeEnum item : values()) {
            if (item.name().equals(code)) {
                return item;
            }
        }
        throw new IllegalArgumentException("未知门店展示指标编码: " + code);
    }

    /**
     * 门店展示指标归属块
     *
     * <p>决定指标叠加进哪个门店出参: 数据流卡片、上链统计卡片、经营总览(取 current)或数据资源数据集卡片</p>
     */
    public enum StoreDisplayTarget {
        /** 数据流卡片 */
        DATAFLOW,
        /** 上链统计卡片 */
        ONCHAIN,
        /** 经营总览 */
        OVERVIEW,
        /** 数据资源数据集卡片 */
        DATASET
    }
}
